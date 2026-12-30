from pathlib import Path
import sys

if len(sys.argv) != 2:
    raise SystemExit("Usage: patch_android.py path/to/app.js")

path = Path(sys.argv[1])
source = path.read_text(encoding="utf-8")

old_download = """  function downloadFile(filename, content, type='application/json') {
    const blob = new Blob([content], { type });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a'); anchor.href = url; anchor.download = filename; document.body.appendChild(anchor); anchor.click(); anchor.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1500);
  }"""

new_download = """  function downloadFile(filename, content, type='application/json') {
    if (window.AndroidBridge && typeof window.AndroidBridge.saveTextFile === 'function') {
      window.AndroidBridge.saveTextFile(filename, type, String(content));
      return;
    }
    const blob = new Blob([content], { type });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a'); anchor.href = url; anchor.download = filename; document.body.appendChild(anchor); anchor.click(); anchor.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1500);
  }"""

old_copy = """  async function copyText(text) {
    try { await navigator.clipboard.writeText(text); toast('Copied to clipboard'); }
    catch { showMessage('Copy unavailable', '<p>Your browser did not grant clipboard access. Use the downloaded JSON file instead.</p>'); }
  }"""

new_copy = """  async function copyText(text) {
    if (window.AndroidBridge && typeof window.AndroidBridge.copyText === 'function') {
      window.AndroidBridge.copyText(String(text));
      toast('Copied to clipboard');
      return;
    }
    try { await navigator.clipboard.writeText(text); toast('Copied to clipboard'); }
    catch { showMessage('Copy unavailable', '<p>Your browser did not grant clipboard access. Use the downloaded JSON file instead.</p>'); }
  }"""

if old_download not in source:
    raise SystemExit("Could not find expected downloadFile() function; refusing to patch an unknown app version.")
if old_copy not in source:
    raise SystemExit("Could not find expected copyText() function; refusing to patch an unknown app version.")

source = source.replace(old_download, new_download, 1)
source = source.replace(old_copy, new_copy, 1)
path.write_text(source, encoding="utf-8")
print(f"Patched Android file-save and clipboard bridge in {path}")
