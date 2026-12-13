param([switch]$IncludeOfflineTour)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
Add-Type -AssemblyName System.Drawing
$root=Join-Path $PSScriptRoot 'app/src/main/assets'
$catalog=Get-Content (Join-Path $root 'catalog.json') -Raw | ConvertFrom-Json
$paths=@($catalog | ForEach-Object {$_.image} | Where-Object {$_})
if($IncludeOfflineTour){$paths+=@(1..4 | ForEach-Object {"tour/panoramas/view$_.jpg"});$paths+=@('tour/vendor/pannellum.js','tour/vendor/pannellum.css','tour/vendor/COPYING')}
$missing=0
foreach($p in ($paths | Select-Object -Unique)){
    $full=Join-Path $root $p
    try {
        if(!(Test-Path $full -PathType Leaf) -or (Get-Item $full).Length -eq 0){throw 'missing or empty'}
        if($p.EndsWith('.jpg')){
            $im=[System.Drawing.Image]::FromFile($full)
            try{if($im.Width -lt 100 -or $im.Height -lt 100){throw 'image dimensions too small'};if($p.StartsWith('tour/panoramas/') -and $im.Width -ne 2*$im.Height){throw 'panorama must be 2:1'}}finally{$im.Dispose()}
        }
        Write-Host "PASS $p" -ForegroundColor Green
    } catch {$missing++;Write-Warning "$p : $_"}
}
if($missing -gt 0){throw "$missing assets missing or invalid. See Doc/Resources.md and setup scripts."}
