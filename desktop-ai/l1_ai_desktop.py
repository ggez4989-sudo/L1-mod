#!/usr/bin/env python3
"""L1-AI Desktop: chat with web search and monitor a running L1-AI Minecraft mod.
Uses only Python's standard library. API keys stay in the local user config.
"""
import json
import os
import re
import threading
import tkinter as tk
from tkinter import ttk, messagebox
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError

APP_DIR = Path.home() / ".l1-ai"
CONFIG_FILE = APP_DIR / "desktop.json"
DEFAULT_API = "http://127.0.0.1:38761"
DEFAULT_MODEL = "gpt-6.3-astra"
SYSTEM_PROMPT = (
    "Jesteś L1-AI, pomocnikiem użytkownika i asystentem Minecraft. "
    "Odpowiadaj po polsku, konkretnie i jasno. Jeśli pytanie wymaga aktualnych "
    "informacji, używaj wyszukiwania internetowego i podawaj źródła jako linki. "
    "Nie twierdź, że wykonałeś akcję w Minecraft, jeśli nie masz potwierdzenia."
)


def load_config():
    try:
        return json.loads(CONFIG_FILE.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return {}


def save_config(data):
    APP_DIR.mkdir(parents=True, exist_ok=True)
    CONFIG_FILE.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    try:
        CONFIG_FILE.chmod(0o600)
    except OSError:
        pass


def http_json(url, token=None, payload=None, timeout=20):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None if payload is None else json.dumps(payload).encode("utf-8")
    req = Request(url, data=data, headers=headers, method="GET" if data is None else "POST")
    try:
        with urlopen(req, timeout=timeout) as response:
            return json.loads(response.read().decode("utf-8"))
    except HTTPError as exc:
        detail = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {exc.code}: {detail[:500]}") from exc
    except (URLError, TimeoutError, OSError) as exc:
        raise RuntimeError(str(exc)) from exc


class L1Desktop(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title("L1-AI | Desktop")
        self.geometry("900x680")
        self.minsize(720, 540)
        self.configure(bg="#101426")
        self.config_data = load_config()
        self.history = []
        self.busy = False
        self.voice_active = False
        self._build()
        self.after(500, self.check_status)
        self.protocol("WM_DELETE_WINDOW", self.on_close)

    def _build(self):
        style = ttk.Style(self)
        style.theme_use("clam")
        style.configure("TFrame", background="#101426")
        style.configure("TLabel", background="#101426", foreground="#e8efff")
        style.configure("TButton", padding=7)
        style.configure("TEntry", padding=6)

        header = ttk.Frame(self, padding=14)
        header.pack(fill="x")
        ttk.Label(header, text="L1-AI", font=("Segoe UI", 22, "bold"),
                  foreground="#62d9ff").pack(side="left")
        self.status_label = ttk.Label(header, text="● Sprawdzanie moda…",
                                      foreground="#ffd479", font=("Segoe UI", 10, "bold"))
        self.status_label.pack(side="right")

        settings = ttk.Frame(self, padding=(14, 0, 14, 10))
        settings.pack(fill="x")
        ttk.Label(settings, text="Klucz API OpenAI").grid(row=0, column=0, sticky="w")
        self.api_key = tk.StringVar(value=self.config_data.get("api_key", ""))
        ttk.Entry(settings, textvariable=self.api_key, show="•", width=42).grid(
            row=1, column=0, padx=(0, 10), sticky="ew")
        ttk.Label(settings, text="Token z panelu moda").grid(row=0, column=1, sticky="w")
        self.token = tk.StringVar(value=self.config_data.get("token", ""))
        ttk.Entry(settings, textvariable=self.token, show="•", width=38).grid(
            row=1, column=1, sticky="ew")
        ttk.Label(settings, text="Adres API moda").grid(row=2, column=0, sticky="w", pady=(8, 0))
        self.base_url = tk.StringVar(value=self.config_data.get("base_url", DEFAULT_API))
        ttk.Entry(settings, textvariable=self.base_url).grid(
            row=3, column=0, sticky="ew", padx=(0, 10))
        ttk.Button(settings, text="Zapisz ustawienia", command=self.save_settings).grid(
            row=3, column=1, sticky="ew")
        settings.columnconfigure(0, weight=1)
        settings.columnconfigure(1, weight=1)

        chat_frame = ttk.Frame(self, padding=(14, 4, 14, 14))
        chat_frame.pack(fill="both", expand=True)
        ttk.Label(chat_frame, text="Rozmowa z L1-AI  •  internet + wyszukiwanie",
                  font=("Segoe UI", 12, "bold"), foreground="#62d9ff").pack(anchor="w", pady=(0, 8))
        self.chat = tk.Text(chat_frame, wrap="word", bg="#171e35", fg="#edf3ff",
                            insertbackground="white", relief="flat", padx=12, pady=10,
                            font=("Segoe UI", 10), state="disabled")
        self.chat.pack(fill="both", expand=True)
        self.chat.tag_configure("user", foreground="#73d9ff", font=("Segoe UI", 10, "bold"))
        self.chat.tag_configure("ai", foreground="#a7efc0", font=("Segoe UI", 10, "bold"))
        self.chat.tag_configure("meta", foreground="#9aa9c7")
        self.chat.tag_configure("error", foreground="#ff9d9d")

        bottom = ttk.Frame(chat_frame)
        bottom.pack(fill="x", pady=(10, 0))
        self.prompt = tk.StringVar()
        entry = ttk.Entry(bottom, textvariable=self.prompt)
        entry.pack(side="left", fill="x", expand=True, padx=(0, 8))
        entry.bind("<Return>", lambda _event: self.send_message())
        self.voice_button = ttk.Button(bottom, text="VOICE", command=self.start_voice_turn)
        self.voice_button.pack(side="left", padx=(0, 8))
        self.send_button = ttk.Button(bottom, text="Wyślij", command=self.send_message)
        self.send_button.pack(side="right")
        self._append("L1-AI", "Cześć! Mogę odpowiadać na pytania i wyszukiwać aktualne informacje w internecie.")
        self._append("INFO", "Wymagany jest klucz API OpenAI. Koszt użycia API zależy od modelu i wyszukiwania.", "meta")

    def _append(self, who, message, tag=None):
        self.chat.configure(state="normal")
        self.chat.insert("end", who + "\n", tag or ("user" if who == "TY" else "ai"))
        self.chat.insert("end", message.strip() + "\n\n")
        self.chat.configure(state="disabled")
        self.chat.see("end")

    def save_settings(self):
        data = {"api_key": self.api_key.get().strip(), "token": self.token.get().strip(),
                "base_url": self.base_url.get().strip().rstrip("/")}
        save_config(data)
        self.config_data = data
        self._append("INFO", "Ustawienia zapisane lokalnie na tym komputerze.", "meta")

    def check_status(self):
        token = self.token.get().strip()
        base = self.base_url.get().strip().rstrip("/")
        if not token:
            self.status_label.configure(text="● Wklej token z moda", foreground="#ffd479")
        else:
            def worker():
                try:
                    data = http_json(base + "/status", token=token, timeout=2)
                    http_json(base + "/heartbeat", token=token, payload={}, timeout=2)
                    label = "● L1-mod działa" + (" • gracz w świecie" if data.get("in_game") else " • poza światem")
                    color = "#82e6a8"
                except Exception:
                    label, color = "● L1-mod nie odpowiada", "#ff9d9d"
                self.after(0, lambda: self.status_label.configure(text=label, foreground=color))
            threading.Thread(target=worker, daemon=True).start()
        self.after(3000, self.check_status)


    def start_voice_turn(self):
        if self.voice_active:
            self.voice_active = False
            self.voice_button.configure(text="Zatrzymywanie…")
            self._append("INFO", "Kończę tryb voice po bieżącej wypowiedzi.", "meta")
            return
        if self.busy:
            return
        if not self.api_key.get().strip():
            messagebox.showwarning("Brak klucza API", "Najpierw wpisz klucz API OpenAI.")
            return
        api_key = self.api_key.get().strip()
        self.voice_active = True
        self.voice_button.configure(text="Zatrzymaj voice", state="normal")
        self._append("VOICE", "Tryb rozmowy włączony. Mów normalnie; po 3 sekundach ciszy L1-AI odpowie.", "meta")
        threading.Thread(target=self._voice_conversation_worker, args=(api_key,), daemon=True).start()

    def _voice_conversation_worker(self, api_key):
        try:
            from voice_io import listen_once, speak_text
            while self.voice_active:
                transcript = listen_once()
                if not self.voice_active:
                    break
                if not transcript:
                    continue
                self.after(0, lambda value=transcript: self._append("TY (VOICE)", value, "user"))
                # Pause microphone processing until any Minecraft action prompt is handled.
                action_prompt_done = threading.Event()
                self.after(0, lambda value=transcript, done=action_prompt_done:
                           self._offer_voice_actions_and_signal(value, done))
                action_prompt_done.wait()
                if not self.voice_active:
                    break
                answer = self._get_ai_answer(transcript, api_key)
                self.after(0, lambda value=answer: self._append("L1-AI", value))
                if self.voice_active:
                    spoken_answer = answer.split("\n\nŹródła:", 1)[0].strip()
                    if spoken_answer:
                        speak_text(spoken_answer)
            self.after(0, lambda: self._append("VOICE", "Tryb rozmowy wyłączony.", "meta"))
        except Exception as exc:
            message = str(exc)
            self.after(0, lambda value=message: self._append("VOICE", "Błąd: " + value, "error"))
        finally:
            self.voice_active = False
            self.after(0, lambda: self.voice_button.configure(text="VOICE", state="normal"))

    def _get_ai_answer(self, user_text, api_key):
        self.history.append({"role": "user", "content": user_text})
        payload = {
            "model": DEFAULT_MODEL,
            "instructions": SYSTEM_PROMPT,
            "tools": [{"type": "web_search"}],
            "input": self.history[-20:],
            "store": False,
        }
        result = http_json("https://api.openai.com/v1/responses",
                           token=api_key, payload=payload, timeout=90)
        answer_parts = []
        citations = []
        for item in result.get("output", []):
            if item.get("type") == "message":
                for part in item.get("content", []):
                    if part.get("type") in ("output_text", "text") and part.get("text"):
                        answer_parts.append(part["text"])
                    for annotation in part.get("annotations", []):
                        if annotation.get("type") == "url_citation":
                            url = annotation.get("url")
                            title = annotation.get("title") or url
                            if url and url not in [entry[1] for entry in citations]:
                                citations.append((title, url))
        answer = "\n".join(answer_parts).strip() or "Nie otrzymałem tekstowej odpowiedzi."
        if citations:
            answer += "\n\nŹródła:\n" + "\n".join(
                f"- {title}: {url}" for title, url in citations[:8]
            )
        self.history.append({"role": "assistant", "content": answer})
        return answer

    def _offer_voice_actions_and_signal(self, transcript, done):
        try:
            self._offer_voice_actions(transcript)
        finally:
            done.set()

    def _offer_voice_actions(self, transcript):
        commands = []
        server_match = re.search(r"\b(?:wejdź|wejdz|połącz się|polacz sie) na serwer ([a-zA-Z0-9_.-]{1,64})", transcript, re.IGNORECASE)
        if server_match:
            commands.append("server " + server_match.group(1))
        command_match = re.search(r"\bwpisz\s+(?:komendę\s+)?(/[^\r\n]+)", transcript, re.IGNORECASE)
        if command_match:
            spoken = command_match.group(1).strip()
            spoken = re.split(r"\s+i\s+powiedz", spoken, maxsplit=1, flags=re.IGNORECASE)[0].strip()
            if spoken and len(spoken) <= 256:
                commands.append(spoken.lstrip("/"))
        if not commands:
            return
        summary = "\n".join("/" + command for command in commands)
        prompt = "L1-AI ma wykonać w swojej grze:\n\n" + summary + "\n\nWykonać?"
        if messagebox.askyesno("Potwierdź komendy Minecraft", prompt):
            token = self.token.get().strip()
            base = self.base_url.get().strip().rstrip("/")
            threading.Thread(target=self._send_voice_commands, args=(commands, token, base), daemon=True).start()

    def _send_voice_commands(self, commands, token, base):
        try:
            if not token:
                raise RuntimeError("Brak tokenu z panelu moda.")
            for command in commands:
                http_json(base + "/task", token=token,
                          payload={"action": "command", "command": command}, timeout=5)
                self.after(0, lambda item=command: self._append("MINECRAFT", "Wysłano: /" + item, "meta"))
        except Exception as exc:
            message = str(exc)
            self.after(0, lambda value=message: self._append("MINECRAFT", "Błąd: " + value, "error"))

    def _voice_failed(self, error):
        self.voice_button.configure(state="normal", text="VOICE")
        self._append("VOICE", error, "error")

    def send_message(self):
        text = self.prompt.get().strip()
        if self.voice_active:
            return
        if not text or self.busy:
            return
        key = self.api_key.get().strip()
        if not key:
            messagebox.showwarning("Brak klucza API", "Wpisz własny klucz API OpenAI w ustawieniach.")
            return
        self.prompt.set("")
        self._append("TY", text)
        self.busy = True
        self.send_button.configure(state="disabled")
        self._append("L1-AI", "Analizuję pytanie…", "meta")
        threading.Thread(target=self._ask_ai, args=(text, key), daemon=True).start()

    def _ask_ai(self, user_text, api_key):
        try:
            self.history.append({"role": "user", "content": user_text})
            payload = {
                "model": DEFAULT_MODEL,
                "instructions": SYSTEM_PROMPT,
                "tools": [{"type": "web_search"}],
                "input": self.history[-20:],
                "store": False,
            }
            result = http_json("https://api.openai.com/v1/responses",
                               token=api_key, payload=payload, timeout=90)
            answer_parts = []
            citations = []
            for item in result.get("output", []):
                if item.get("type") == "message":
                    for part in item.get("content", []):
                        if part.get("type") in ("output_text", "text") and part.get("text"):
                            answer_parts.append(part["text"])
                        for annotation in part.get("annotations", []):
                            if annotation.get("type") == "url_citation":
                                url = annotation.get("url")
                                title = annotation.get("title") or url
                                if url and url not in [entry[1] for entry in citations]:
                                    citations.append((title, url))
            answer = "\n".join(answer_parts).strip() or "Nie otrzymałem tekstowej odpowiedzi."
            if citations:
                answer += "\n\nŹródła:\n" + "\n".join(
                    f"- {title}: {url}" for title, url in citations[:8]
                )
            self.history.append({"role": "assistant", "content": answer})
            self.after(0, lambda: self._finish_answer(answer))
        except Exception as exc:
            self.history.pop() if self.history and self.history[-1].get("role") == "user" else None
            error_message = str(exc)
            self.after(0, lambda message=error_message: self._finish_error(message))

    def _finish_answer(self, answer):
        self._append("L1-AI", answer)
        self._finish()

    def _finish_error(self, error):
        self._append("BŁĄD", error, "error")
        self.voice_button.configure(state="normal", text="VOICE")
        self._finish()

    def _finish(self):
        self.busy = False
        self.send_button.configure(state="normal")

    def on_close(self):
        self.save_settings()
        self.destroy()


if __name__ == "__main__":
    L1Desktop().mainloop()
