$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$assets = Join-Path $PSScriptRoot 'app/src/main/assets'
$vendor = Join-Path $assets 'tour/vendor'
$panos = Join-Path $assets 'tour/panoramas'
$art = Join-Path $assets 'artifacts'
New-Item -ItemType Directory -Force -Path $vendor,$panos,$art | Out-Null
function Download([string]$url,[string]$file) {
    $temp = "$file.tmp"
    & curl.exe --fail --location --retry 2 --connect-timeout 20 --max-time 120 --user-agent 'HeritageQuestStudent/1.0 (Android educational prototype)' --output $temp $url
    if ($LASTEXITCODE -ne 0) { Remove-Item $temp -Force -ErrorAction SilentlyContinue; throw "Download failed: $url" }
    Move-Item -Force $temp $file
}
Download 'https://cdn.jsdelivr.net/npm/pannellum@2.5.7/build/pannellum.js' (Join-Path $vendor 'pannellum.js')
Download 'https://cdn.jsdelivr.net/npm/pannellum@2.5.7/build/pannellum.css' (Join-Path $vendor 'pannellum.css')
try { Download 'https://cdn.jsdelivr.net/npm/pannellum@2.5.7/COPYING' (Join-Path $vendor 'COPYING') } catch { Write-Warning 'Download the MIT COPYING file manually from the official tagged Pannellum repository before distributing.' }
$files = @(
    '360 panorama - Initial room in Hovhannes Tumanyan house museum in Dsegh.jpg',
    '360 panorama - Room in Hovhannes Tumanyan house museum in Dsegh.jpg',
    '360 panorama - Room in Hovhannes Tumanyan house museum in Dsegh 2.jpg',
    '360 panorama - Monument to Hovhannes Tumanuan in his house museum in Dsegh.jpg'
)
Add-Type -AssemblyName System.Drawing
for($i=0;$i -lt $files.Count;$i++) {
    $fileName=$files[$i]
    $dest=Join-Path $panos ('view'+($i+1)+'.jpg')
    $original="$dest.original.jpg"
    $url='https://commons.wikimedia.org/wiki/Special:FilePath/'+[Uri]::EscapeDataString($fileName.Replace(' ','_'))
    try {
        Download $url $original
        $img=[System.Drawing.Image]::FromFile($original)
        try {
            if ($img.Width -ne 2*$img.Height) {throw 'Expected a complete 2:1 panorama'}
            $bmp=New-Object System.Drawing.Bitmap(3840,1920)
            try { $graphics=[System.Drawing.Graphics]::FromImage($bmp);try {$graphics.InterpolationMode=[System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic;$graphics.DrawImage($img,0,0,3840,1920)} finally {$graphics.Dispose()};$bmp.Save($dest,[System.Drawing.Imaging.ImageFormat]::Jpeg) } finally {$bmp.Dispose()}
        } finally {$img.Dispose()}
        Remove-Item $original -Force
        Write-Host "Saved $dest" -ForegroundColor Green
    } catch {Write-Warning "View $($i+1) failed: $_. Download manually from its Commons file page in Doc/Resources.md."}
}
$items=@(@{id=45434;name='wave.jpg'},@{id=255154;name='amphora.jpg'})
foreach($item in $items){try{$obj=Invoke-RestMethod -Uri ('https://collectionapi.metmuseum.org/public/collection/v1/objects/'+$item.id) -TimeoutSec 60;if($obj.isPublicDomain -ne $true -or !$obj.primaryImageSmall){throw 'No confirmed public-domain image'};Download $obj.primaryImageSmall (Join-Path $art $item.name)}catch{Write-Warning "Met object $($item.id): $_. Use only a confirmed Open Access image from its collection page."}}
Write-Host 'Resource setup finished. Check that four view JPGs, two artifact JPGs, Pannellum JS/CSS and COPYING exist. Any warnings need manual correction.'
