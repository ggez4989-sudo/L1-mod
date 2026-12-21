"""Optional push-to-talk voice I/O for L1-AI Desktop.

Install: pip install -r desktop-ai/requirements-voice.txt
Audio is recorded only after the user presses the voice button.
"""
import io
import json
import sounddevice as sd
import soundfile as sf
from urllib.request import Request, urlopen
from urllib.error import HTTPError


def _api_request(url, api_key, payload, content_type):
    request = Request(
        url,
        data=payload,
        headers={
            "Authorization": "Bearer " + api_key,
            "Content-Type": content_type,
        },
        method="POST",
    )
    try:
        with urlopen(request, timeout=90) as response:
            return response.read()
    except HTTPError as exc:
        detail = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"OpenAI API HTTP {exc.code}: {detail[:400]}") from exc


def record_and_transcribe(api_key, seconds=6):
    """Record a short Polish voice message and return its transcription."""
    audio = sd.rec(
        int(seconds * 16000),
        samplerate=16000,
        channels=1,
        dtype="int16",
    )
    sd.wait()
    wav_buffer = io.BytesIO()
    sf.write(wav_buffer, audio, 16000, format="WAV", subtype="PCM_16")
    wav_data = wav_buffer.getvalue()

    boundary = "----L1VoiceBoundary7MA4YWxkTrZu0gW"
    body = (
        f"--{boundary}\r\n"
        'Content-Disposition: form-data; name="model"\r\n\r\n'
        "whisper-1\r\n"
        f"--{boundary}\r\n"
        'Content-Disposition: form-data; name="language"\r\n\r\n'
        "pl\r\n"
        f"--{boundary}\r\n"
        'Content-Disposition: form-data; name="file"; filename="l1-voice.wav"\r\n'
        "Content-Type: audio/wav\r\n\r\n"
    ).encode("utf-8") + wav_data + f"\r\n--{boundary}--\r\n".encode("utf-8")

    raw = _api_request(
        "https://api.openai.com/v1/audio/transcriptions",
        api_key,
        body,
        "multipart/form-data; boundary=" + boundary,
    )
    result = json.loads(raw.decode("utf-8"))
    transcript = result.get("text", "").strip()
    if not transcript:
        raise RuntimeError("Nie rozpoznano wypowiedzi. Spróbuj ponownie.")
    return transcript


def speak_text(text, api_key):
    """Generate and play a spoken Polish answer."""
    payload = json.dumps({
        "model": "gpt-4o-mini-tts",
        "voice": "alloy",
        "input": text[:3500],
        "instructions": "Mów po polsku, naturalnie, wyraźnie i spokojnym tempem.",
        "response_format": "wav",
    }).encode("utf-8")
    audio_bytes = _api_request(
        "https://api.openai.com/v1/audio/speech",
        api_key,
        payload,
        "application/json",
    )
    audio, sample_rate = sf.read(io.BytesIO(audio_bytes), dtype="float32")
    sd.play(audio, sample_rate)
    sd.wait()
