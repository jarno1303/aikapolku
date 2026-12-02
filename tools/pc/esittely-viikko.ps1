# AikaPolku: esittelyviikko tabletille (Villa Esimerkki, Aino, Eero ja Liisa; Eeron lääkäripäivä).
#
# Esittely (kääntää, asentaa tabletille, luo tiedot ja ottaa kuvat):
#   powershell -ExecutionPolicy Bypass -File "$env:USERPROFILE\AndroidStudioProjects\AikaPolku\tarkistukset\esittely-viikko.ps1" -branch <haara>
# Esittelyn jälkeen tabletin omat tiedot takaisin (ei käännöstä):
#   ... esittely-viikko.ps1 -palauta
#
# Tabletti kaapelilla tai langattomasti (yhdista-tabletti.ps1 -eiTestia). Jos yhteydessä on useampi
# laite, esittely tehdään tablettiin. Tabletin omat tiedot otetaan talteen ensimmäisellä kerralla
# ja palautetaan -palauta-ajolla. Kuvat: tarkistukset\<aika>\esittely (Claude lukee ne sieltä).

param(
    [string]$branch = '',
    [switch]$palauta,
    [ValidateSet('kaikki', 'aja')]
    [string]$vaihe = 'kaikki',
    [string]$apk = '',
    [string]$testApk = '',
    [string]$kansio = ''
)

$ErrorActionPreference = 'Continue'
try { [Console]::OutputEncoding = [Text.Encoding]::UTF8 } catch {}
$projekti = "$env:USERPROFILE\AndroidStudioProjects\AikaPolku"
$paketti = 'fi.aikapolku.app'
$runner = "$paketti.test/androidx.test.runner.AndroidJUnitRunner"

# Esittely: käännös ja testipaketti aja-aikapolku.ps1:llä, joka kutsuu tätä vaiheella "aja".
if (-not $palauta -and $vaihe -eq 'kaikki') {
    if (-not $branch) { Write-Host "Anna haara: -branch <haara>" -ForegroundColor Yellow; exit 1 }
    & powershell -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot 'aja-aikapolku.ps1') -branch $branch -esittely
    exit $LASTEXITCODE
}

$sdk = $null
$lp = Get-Content "$projekti\local.properties" -ErrorAction SilentlyContinue | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
if ($lp) { $sdk = ($lp -replace '^sdk\.dir=', '') -replace '\\:', ':' -replace '\\\\', '\' }
if (-not $sdk) { $sdk = "$env:LOCALAPPDATA\Android\Sdk" }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
if (-not (Test-Path $adb)) { Write-Host "VIRHE: adb puuttuu ($adb)" -ForegroundColor Yellow; exit 1 }
& $adb start-server 2>$null | Out-Null

# Laite: tabletti, jos yhteydessä on useampi; muuten ainoa laite.
$laitteet = @(& $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\tdevice$' } | ForEach-Object { ($_ -split "`t")[0] })
if ($laitteet.Count -eq 0) {
    Write-Host "VIRHE: yhtään laitetta ei ole yhteydessä. Kytke tabletti kaapelilla tai aja ensin yhdista-tabletti.ps1 -eiTestia." -ForegroundColor Yellow
    exit 1
}
$tabletit = @($laitteet | Where-Object { (& $adb -s $_ shell getprop ro.build.characteristics 2>$null | Out-String) -match 'tablet' })
$laite = if ($tabletit.Count -ge 1) { $tabletit[0] } elseif ($laitteet.Count -eq 1) { $laitteet[0] } else { $null }
if (-not $laite) {
    Write-Host "VIRHE: tablettia ei tunnistettu, ja yhteydessä on useampi laite:" -ForegroundColor Yellow
    & $adb devices -l
    exit 1
}
$malli = (& $adb -s $laite shell getprop ro.product.model 2>$null | Out-String).Trim()
Write-Host "Laite: $malli ($laite)"
& $adb -s $laite shell input keyevent KEYCODE_WAKEUP 2>$null | Out-Null
& $adb -s $laite shell wm dismiss-keyguard 2>$null | Out-Null

if ($palauta) {
    Write-Host "Palautetaan tabletin omat tiedot (esittelyä edeltävät)..." -ForegroundColor Cyan
    $vastaus = (& $adb -s $laite shell am instrument -w -r -e esittely palauta -e class "$paketti.EsittelyPalautusDeviceTest" $runner 2>&1 | Out-String)
    & $adb -s $laite shell am force-stop $paketti 2>$null | Out-Null
    if ($vastaus -match 'OK \(1 test\)') {
        Write-Host "PALAUTETTU. Tabletissa ovat taas esittelyä edeltävät tiedot." -ForegroundColor Green
        exit 0
    }
    Write-Host "Palautus ei onnistunut:" -ForegroundColor Yellow
    Write-Host $vastaus
    if ($vastaus -match 'ei ole tallessa') { Write-Host "Esittelyä ei ole tehty tähän tablettiin (tai se on jo palautettu)." -ForegroundColor Yellow }
    exit 1
}

if (-not $kansio) { $kansio = "$projekti\tarkistukset\esittely-$(Get-Date -Format 'yyyyMMdd-HHmm')" }
New-Item -ItemType Directory -Force $kansio | Out-Null
$tulos = "$kansio\esittely.txt"

Write-Host "Asennetaan sovellus ja testipaketti tabletille (päivityksenä)..."
foreach ($pari in @(@($apk, $false), @($testApk, $true))) {
    $tiedosto = $pari[0]
    if (-not (Test-Path $tiedosto)) { Write-Host "VIRHE: APK puuttuu ($tiedosto)" -ForegroundColor Yellow; exit 1 }
    if ($pari[1]) { $v = (& $adb -s $laite install -r -t $tiedosto 2>&1 | Out-String).Trim() }
    else { $v = (& $adb -s $laite install -r $tiedosto 2>&1 | Out-String).Trim() }
    "$tiedosto`n$v" | Out-File $tulos -Append -Encoding utf8
    if ($v -notmatch 'Success') { Write-Host "VIRHE: asennus ei onnistunut: $v" -ForegroundColor Yellow; exit 1 }
}

# Näyttö auki koko ajon ajaksi (langaton tabletti ei lataudu kaapelista).
$sammuu = (& $adb -s $laite shell settings get system screen_off_timeout 2>$null | Out-String).Trim()
& $adb -s $laite shell settings put system screen_off_timeout 1800000 2>$null | Out-Null
& $adb -s $laite logcat -c 2>$null | Out-Null

Write-Host "Luodaan esittelyviikko ja otetaan kuvat (noin 1-2 min). Älä koske tablettiin." -ForegroundColor Cyan
$vastaus = (& $adb -s $laite shell am instrument -w -r -e esittely true -e class "$paketti.EsittelyViikkoDeviceTest" $runner 2>&1 | Out-String)
$vastaus | Out-File $tulos -Append -Encoding utf8
if ($sammuu -match '^\d+$') { & $adb -s $laite shell settings put system screen_off_timeout $sammuu 2>$null | Out-Null }
& $adb -s $laite logcat -d -t 3000 2>$null | Out-File "$kansio\esittely-logcat.txt" -Encoding utf8

# Kuvat PC:lle.
$kuvat = "$kansio\esittely"
New-Item -ItemType Directory -Force $kuvat | Out-Null
& $adb -s $laite pull /sdcard/Pictures/AikaPolku-esittely "$kansio" 2>&1 | Out-File "$kansio\esittely-haku.txt" -Encoding utf8
Get-ChildItem "$kansio\AikaPolku-esittely\*.png" -ErrorAction SilentlyContinue | Move-Item -Destination $kuvat -Force
Remove-Item "$kansio\AikaPolku-esittely" -Recurse -Force -ErrorAction SilentlyContinue
$maara = @(Get-ChildItem "$kuvat\*.png" -ErrorAction SilentlyContinue).Count

# Sovellus auki esittelyä varten.
& $adb -s $laite shell monkey -p $paketti -c android.intent.category.LAUNCHER 1 2>$null | Out-Null

if ($vastaus -match 'OK \(1 test\)') {
    Write-Host "ESITTELYVIIKKO VALMIS tabletissa. Kuvia $maara kpl: $kuvat" -ForegroundColor Green
    Write-Host "Testitila on päällä: yläreunan Asiakas / Ohjaaja -vaihto. Eeron lääkäripäivä on $(if ((Get-Date).DayOfWeek -in 'Saturday','Sunday') { 'seuraavana maanantaina' } else { 'tänään' })."
    Write-Host "Esittelyn jälkeen omat tiedot takaisin: esittely-viikko.ps1 -palauta"
    exit 0
}
Write-Host "Esittelyn luonti ei onnistunut. Kerro Claudelle, se lukee tuloksen kansiosta $kansio" -ForegroundColor Yellow
exit 1
