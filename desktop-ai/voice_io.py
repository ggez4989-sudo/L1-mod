"""Windows-native voice I/O for L1-AI. No pip audio packages required."""
import base64
import os
import subprocess


def _run_powershell(script, timeout=30):
    if os.name != "nt":
        raise RuntimeError("Voice bez dodatkowych pakietów jest obecnie obsługiwany w Windows.")
    encoded = base64.b64encode(script.encode("utf-16le")).decode("ascii")
    result = subprocess.run(
        ["powershell.exe", "-NoLogo", "-NoProfile", "-NonInteractive",
         "-ExecutionPolicy", "Bypass", "-EncodedCommand", encoded],
        capture_output=True, text=True, encoding="utf-8", errors="replace",
        timeout=timeout, creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0),
    )
    if result.returncode != 0:
        detail = (result.stderr or result.stdout).strip()
        raise RuntimeError(detail[-1200:] or "Windows Speech API returned an error.")
    return result.stdout.strip()


def listen_once():
    """Recognize one Polish utterance; three seconds of silence ends the turn."""
    script = r"""
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Speech
$engine = New-Object System.Speech.Recognition.SpeechRecognitionEngine
try {
    $engine.SetInputToDefaultAudioDevice()
    $engine.LoadGrammar((New-Object System.Speech.Recognition.DictationGrammar))
    $engine.InitialSilenceTimeout = [TimeSpan]::FromSeconds(12)
    $engine.BabbleTimeout = [TimeSpan]::FromSeconds(0)
    $engine.EndSilenceTimeout = [TimeSpan]::FromSeconds(3)
    $engine.EndSilenceTimeoutAmbiguous = [TimeSpan]::FromSeconds(3)
    $result = $engine.Recognize()
    if ($null -ne $result -and -not [String]::IsNullOrWhiteSpace($result.Text)) {
        [Console]::WriteLine($result.Text.Trim())
    }
}
finally { $engine.Dispose() }
"""
    output = _run_powershell(script, timeout=22)
    return output if output else None


def speak_text(text):
    """Speak with an installed Windows voice, preferring Polish."""
    safe_text = str(text)[:3500].replace("'", "''")
    script = r"""
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Speech
$synth = New-Object System.Speech.Synthesis.SpeechSynthesizer
try {
    $polish = $synth.GetInstalledVoices() | Where-Object { $_.VoiceInfo.Culture.Name -like 'pl-*' } | Select-Object -First 1
    if ($null -ne $polish) { $synth.SelectVoice($polish.VoiceInfo.Name) }
    $synth.Rate = 0
    $synth.Volume = 100
    $synth.Speak('""" + safe_text + r"""')
}
finally { $synth.Dispose() }
"""
    _run_powershell(script, timeout=90)
