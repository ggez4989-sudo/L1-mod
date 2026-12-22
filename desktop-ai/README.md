# L1-AI Desktop

Osobny program na komputerze do rozmowy z L1-AI oraz sprawdzania, czy mod Minecraft jest uruchomiony.

## Wymagania
- Python 3.10 lub nowszy
- Klucz API OpenAI z dostępem do Responses API
- Uruchomiony Minecraft z modem L1-AI i włączonym lokalnym API

Cała aplikacja korzysta z biblioteki standardowej Pythona. Voice używa wbudowanych mechanizmów mowy Windows/.NET — nie trzeba instalować pakietów Python.

## Voice (ciągła rozmowa bez przycisku nagrywania)

1. Uruchom aplikację na Windows i kliknij **VOICE**.
2. Mów normalnie — mikrofon nasłuchuje cały czas.
3. Gdy skończysz mówić i miną **3 sekundy ciszy**, L1-AI rozpozna wypowiedź, odpowie i odczyta odpowiedź głosem. Gdy nic nie mówisz, sprawdza mikrofon w krótkich cyklach, więc zatrzymanie voice nie powinno czekać pełnych 12 sekund.
4. Po odpowiedzi sam wraca do nasłuchiwania. Możesz mówić dalej bez klikania przycisku.
5. Kliknij **Zatrzymaj voice**, aby zakończyć rozmowę.

Voice korzysta z Windows Speech Recognition i Windows Speech Synthesis przez .NET System.Speech. Nie wymaga pip, sounddevice, soundfile ani dodatkowych paczek audio. Do rozpoznawania i odczytu po polsku system Windows musi mieć zainstalowaną obsługę mowy/język polski. Wymagany jest mikrofon, głośniki i klucz API OpenAI. Sam czat nadal korzysta z API i może generować koszty.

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

Program odpytuje lokalny endpoint moda co 3 sekundy i wysyła heartbeat. Status pokaże, czy API moda odpowiada i czy postać jest w świecie; po utracie heartbeat status kontrolera wraca do oczekiwania.

## Internet i prywatność
- Model korzysta z narzędzia \`web_search\` w OpenAI Responses API, więc może wyszukiwać aktualne informacje w internecie i podawać źródła.
- Wymaga połączenia z internetem i klucza API. Korzystanie z API może być płatne; sprawdź limity i ceny na swoim koncie przed użyciem.
- Klucz API i token moda są przechowywane lokalnie w \`~/.l1-ai/desktop.json\`, nie w repozytorium.
- Nie wpisuj klucza API do czatu ani nie wysyłaj go innym osobom.
- Czat jest wysyłany do usługi OpenAI. Nie wpisuj haseł ani prywatnych danych.
- Program nie uruchamia Minecrafta i nie loguje się na konto. Mod musi być uruchomiony osobno.

## Model
Domyślnie używany jest \`gpt-6.3-astra\` z narzędziem web search. Jeśli model nie jest dostępny na Twoim koncie API, zmień stałą \`DEFAULT_MODEL\` w \`l1_ai_desktop.py\` na model dostępny w Twoim projekcie API.
