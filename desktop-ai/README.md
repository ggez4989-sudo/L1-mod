# L1-AI Desktop

Osobna aplikacja Windows do rozmowy z lokalnym L1-AI i połączenia z modem Minecraft.

## Wymagania
- Windows 10/11
- Python 3.10 lub nowszy
- Ollama dla Windows
- Model lokalny, domyślnie `gemma4:12b` (zapasowy: `qwen2.5:3b`)
- Uruchomiony Minecraft z modem L1-AI i włączonym lokalnym API

## Pierwsze uruchomienie lokalnego AI

1. Zainstaluj Ollama: https://ollama.com/download
2. Otwórz terminal Windows i wpisz:
   ```bash
   ollama run gemma4:12b
   ```
3. Poczekaj na pobranie modelu. Pierwsze pobranie wymaga internetu.
4. Uruchom `start_windows.bat` w folderze `desktop-ai`.
5. W aplikacji ustaw model `gemma4:12b` i adres Ollama `http://127.0.0.1:11434`.

Po pobraniu model działa lokalnie. Rozmowy nie są wysyłane do OpenAI i nie potrzebują klucza API OpenAI. Aplikacja nie ma w tej wersji wbudowanego wyszukiwania internetu.

## Voice

1. Uruchom aplikację i kliknij **VOICE**.
2. Mów normalnie — po 3 sekundach ciszy wypowiedź zostanie rozpoznana.
3. L1-AI odpowie lokalnym modelem i odczyta odpowiedź głosem.
4. Po odpowiedzi wróci do nasłuchiwania. Kliknij **Zatrzymaj voice**, aby zakończyć.

Voice używa Windows Speech Recognition i Windows Speech Synthesis przez .NET System.Speech. Nie wymaga dodatkowych pakietów Python audio. Do rozpoznawania i odczytu po polsku Windows musi mieć zainstalowaną obsługę mowy/język polski.

## Połączenie z modemem

1. W Minecraft naciśnij **Right Shift** i wybierz **Uruchom API**.
2. Kliknij **Pokaż / ukryj token API** w panelu moda.
3. Skopiuj token do pola **Token z panelu moda** w aplikacji.
4. Zostaw adres API moda jako `http://127.0.0.1:38761`.
5. Kliknij **Zapisz ustawienia**.

Aplikacja sprawdza mod co 3 sekundy i wysyła heartbeat. Token oraz ustawienia są przechowywane lokalnie w `~/.l1-ai/desktop.json`.

## Uruchomienie

Windows: uruchom `start_windows.bat` albo wpisz:
```bash
python l1_ai_desktop.py
```

## Wymagania sprzętowe i wydajność

Model `gemma4:12b` jest głównym modelem L1-AI; `qwen2.5:3b` pozostaje lżejszą opcją zapasową. Szybkość zależy od pamięci RAM, GPU i ustawień Ollama. Jeśli model nie działa płynnie, zamknij inne wymagające programy.
