# L1-AI Desktop

Osobny program na komputerze do rozmowy z L1-AI oraz sprawdzania, czy mod Minecraft jest uruchomiony.

## Wymagania
- Python 3.10 lub nowszy
- Klucz API OpenAI z dostępem do Responses API
- Uruchomiony Minecraft z modem L1-AI i włączonym lokalnym API

Podstawowy czat korzysta z biblioteki standardowej Pythona. Funkcje voice wymagają dodatkowych pakietów audio.

## Voice (rozmowa głosowa)

1. Zainstaluj zależności: `python -m pip install -r requirements-voice.txt` (w katalogu `desktop-ai`).
2. W aplikacji kliknij **VOICE** i mów przez około 6 sekund.
3. L1-AI zamieni mowę na tekst, odpowie, a następnie odczyta odpowiedź głosem.
4. Nagrywanie uruchamia się wyłącznie po kliknięciu przycisku. Wymagany jest mikrofon, głośniki i klucz API.

Rozpoznawanie mowy korzysta z endpointu transkrypcji, a synteza z endpointu audio OpenAI. Koszty API mogą się naliczać.

## Uruchomienie
Windows: uruchom \`start_windows.bat\` albo wpisz w terminalu:

\`\`\`bash
python l1_ai_desktop.py
\`\`\`

Linux/macOS:

\`\`\`bash
python3 l1_ai_desktop.py
\`\`\`

## Konfiguracja
1. W Minecraft naciśnij Right Shift i wybierz **Uruchom API**.
2. Skopiuj token pokazany w panelu moda.
3. Wklej token do pola „Token z panelu moda”.
4. Wklej własny klucz API OpenAI do pola „Klucz API OpenAI”.
5. Kliknij „Zapisz ustawienia” i rozmawiaj z AI.

Program odpytuje lokalny endpoint moda co 3 sekundy. Status pokaże, czy API moda odpowiada i czy postać jest w świecie.

## Internet i prywatność
- Model korzysta z narzędzia \`web_search\` w OpenAI Responses API, więc może wyszukiwać aktualne informacje w internecie i podawać źródła.
- Wymaga połączenia z internetem i klucza API. Korzystanie z API może być płatne; sprawdź limity i ceny na swoim koncie przed użyciem.
- Klucz API i token moda są przechowywane lokalnie w \`~/.l1-ai/desktop.json\`, nie w repozytorium.
- Nie wpisuj klucza API do czatu ani nie wysyłaj go innym osobom.
- Czat jest wysyłany do usługi OpenAI. Nie wpisuj haseł ani prywatnych danych.
- Program nie uruchamia Minecrafta i nie loguje się na konto. Mod musi być uruchomiony osobno.

## Model
Domyślnie używany jest \`gpt-6.3-astra\` z narzędziem web search. Jeśli model nie jest dostępny na Twoim koncie API, zmień stałą \`DEFAULT_MODEL\` w \`l1_ai_desktop.py\` na model dostępny w Twoim projekcie API.
