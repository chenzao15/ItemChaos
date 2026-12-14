param([string]$Out = 'J:\DaFEIYU\itemchaos\shots\grab.png', [int]$TimeoutSec = 12)
Add-Type @"
using System;using System.Runtime.InteropServices;
public class GrabK { [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr h,uint m,IntPtr w,IntPtr l); [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr h); }
"@
$p = Get-Process java -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -like '*Minecraft*' } | Select-Object -First 1
if (-not $p) { Write-Output 'MC window not found'; exit 1 }
$h = $p.MainWindowHandle
$dir = 'J:\DaFEIYU\itemchaos\fabric\run\screenshots'
$before = @(Get-ChildItem $dir -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Name)
[GrabK]::SetForegroundWindow($h) | Out-Null
Start-Sleep -Milliseconds 300
[GrabK]::PostMessage($h,0x0100,[IntPtr]0x71,[IntPtr]0) | Out-Null
Start-Sleep -Milliseconds 100
[GrabK]::PostMessage($h,0x0101,[IntPtr]0x71,[IntPtr]0) | Out-Null
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$new = $null
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Milliseconds 300
    $new = Get-ChildItem $dir -ErrorAction SilentlyContinue | Where-Object { $before -notcontains $_.Name } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($new -and $new.Length -gt 1000) { break }
}
if (-not $new) { Write-Output 'no new screenshot'; exit 1 }
Copy-Item $new.FullName $Out -Force
Write-Output ("grabbed {0} -> {1}" -f $new.Name, $Out)
