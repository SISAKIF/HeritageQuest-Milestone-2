# Downloads the two public-domain collection images used in the Milestone 2 demo.
# Run from Windows PowerShell. The panorama resources are optional for this milestone.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$art = Join-Path $PSScriptRoot 'app/src/main/assets/artifacts'
New-Item -ItemType Directory -Force -Path $art | Out-Null
Add-Type -AssemblyName System.Drawing
$items = @(@{id=45434;name='wave.jpg'}, @{id=255154;name='amphora.jpg'})
$failures=0
foreach ($item in $items) {
    $dest=Join-Path $art $item.name
    $tmp="$dest.download"
    try {
        $obj=Invoke-RestMethod -Uri ('https://collectionapi.metmuseum.org/public/collection/v1/objects/'+$item.id) -TimeoutSec 60
        if($obj.isPublicDomain -ne $true -or !$obj.primaryImageSmall) {throw 'No confirmed public-domain image from The Met API.'}
        & curl.exe --fail --location --retry 2 --connect-timeout 20 --max-time 120 --output $tmp $obj.primaryImageSmall
        if ($LASTEXITCODE -ne 0) {throw 'Image download failed.'}
        $img=[System.Drawing.Image]::FromFile($tmp)
        try {
            if($img.Width -lt 100 -or $img.Height -lt 100){throw 'Image dimensions invalid.'}
            $img.Save($dest,[System.Drawing.Imaging.ImageFormat]::Jpeg)
        } finally {$img.Dispose()}
        Write-Host "Saved $dest" -ForegroundColor Green
    } catch {
        $failures++
        Write-Warning "Object $($item.id): $_. Open https://www.metmuseum.org/art/collection/search/$($item.id), verify Public Domain/Open Access, then save the actual image as $dest."
    } finally { Remove-Item $tmp -Force -ErrorAction SilentlyContinue }
}
if ($failures -gt 0) {throw 'Some images were not downloaded. Resolve warnings before demonstrating image/zoom features.'}
Write-Host 'Both collection images ready. Rebuild app to include them.' -ForegroundColor Green
