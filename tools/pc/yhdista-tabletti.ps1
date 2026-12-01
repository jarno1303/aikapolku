# AikaPolku: tabletti langattomasti + puhelin kaapelilla, sitten kahden laitteen testi.
#
# Kun PC:hen saa kerrallaan vain yhden laitteen USB:llä:
#   powershell -ExecutionPolicy Bypass -File "$env:USERPROFILE\AndroidStudioProjects\AikaPolku\tarkistukset\yhdista-tabletti.ps1" -branch <haara>
#
# 1) Tabletti kaapelilla: avataan sille langaton adb (portti 5555) ja luetaan sen Wi-Fi-osoite.
# 2) Kaapeli puhelimeen: odotetaan, kunnes molemmat näkyvät (tabletti Wi-Fin kautta, puhelin kaapelilla).
# 3) Käynnistetään aja-aikapolku.ps1 -kaksiLaitetta (tunnistaa tabletin paikan laitteeksi).
# Tabletti on langaton, koska testi katkaisee puhelimen Wi-Fin hetkeksi (kohta 7).
# Langaton yhteys säilyy, kunnes tabletti käynnistyy uudelleen tai vaihtaa verkkoa.

param(
    [string]$branch = '',
    [switch]$eiTestia
)

$ErrorActionPreference = 'Continue'
try { [Console]::OutputEncoding = [Text.Encoding]::UTF8 } catch {}
$projekti = "$env:USERPROFILE\AndroidStudioProjects\AikaPolku"
$portti = 5555

$sdk = $null
$lp = Get-Content "$projekti\local.properties" -ErrorAction SilentlyContinue | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
if ($lp) { $sdk = ($lp -replace '^sdk\.dir=', '') -replace '\\:', ':' -replace '\\\\', '\' }
if (-not $sdk) { $sdk = "$env:LOCALAPPDATA\Android\Sdk" }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
if (-not (Test-Path $adb)) { Write-Host "VIRHE: adb puuttuu ($adb)" -ForegroundColor Yellow; exit 1 }
& $adb start-server 2>$null | Out-Null

function Laitteet {
    @(& $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\tdevice$' } | ForEach-Object { ($_ -split "`t")[0] })
}
function UsbLaitteet { @(Laitteet | Where-Object { $_ -notmatch ':\d+$' }) }
function OnTabletti($s) { (& $adb -s $s shell getprop ro.build.characteristics 2>$null | Out-String) -match 'tablet' }
function Malli($s) { (& $adb -s $s shell getprop ro.product.model 2>$null | Out-String).Trim() }
function Odota($viesti, [scriptblock]$ehto, $sekunnit = 300) {
    Write-Host $viesti -ForegroundColor Cyan
    $loppu = (Get-Date).AddSeconds($sekunnit)
    while ((Get-Date) -lt $loppu) {
        if (& $ehto) { return $true }
        Start-Sleep -Seconds 2
    }
    return $false
}

# --- 1. Tabletti kaapelilla -> langaton yhteys ---
$langaton = @(Laitteet | Where-Object { $_ -match ':\d+$' } | Where-Object { OnTabletti $_ }) | Select-Object -First 1
if ($langaton) {
    Write-Host "Tabletti on jo langattomasti yhteydessä: $(Malli $langaton) ($langaton)" -ForegroundColor Green
} else {
    $ok = Odota "1) Kytke TABLETTI kaapelilla, avaa näytön lukitus ja salli USB-virheenkorjaus..." {
        @(UsbLaitteet | Where-Object { OnTabletti $_ }).Count -ge 1
    }
    if (-not $ok) { Write-Host "VIRHE: tablettia ei löytynyt kaapelilla." -ForegroundColor Yellow; & $adb devices -l; exit 1 }
    $usb = @(UsbLaitteet | Where-Object { OnTabletti $_ })[0]
    Write-Host "Tabletti: $(Malli $usb) ($usb)"

    # Wi-Fi-osoite (wlan0).
    $ip = $null
    $osoitteet = (& $adb -s $usb shell ip -f inet addr show wlan0 2>$null | Out-String)
    if ($osoitteet -match 'inet (\d+\.\d+\.\d+\.\d+)') { $ip = $Matches[1] }
    if (-not $ip) {
        $reitti = (& $adb -s $usb shell ip route 2>$null | Out-String)
        if ($reitti -match 'wlan\d+.*src (\d+\.\d+\.\d+\.\d+)') { $ip = $Matches[1] }
    }
    if (-not $ip) { Write-Host "VIRHE: tabletilla ei ole Wi-Fi-osoitetta. Yhdistä se samaan Wi-Fiin kuin puhelin." -ForegroundColor Yellow; exit 1 }
    Write-Host "Tabletin Wi-Fi-osoite: $ip"

    & $adb -s $usb tcpip $portti 2>&1 | Out-Host
    Start-Sleep -Seconds 4
    $langaton = "${ip}:$portti"
    $yhdistetty = $false
    foreach ($yritys in 1..5) {
        $vastaus = (& $adb connect $langaton 2>&1 | Out-String).Trim()
        Write-Host "  adb connect: $vastaus"
        if ((Laitteet) -contains $langaton) { $yhdistetty = $true; break }
        Start-Sleep -Seconds 3
    }
    if (-not $yhdistetty) {
        Write-Host "VIRHE: langaton yhteys tablettiin ei auennut. Ovatko PC ja tabletti samassa verkossa?" -ForegroundColor Yellow
        exit 1
    }
    Write-Host "Tabletti yhdistetty langattomasti: $langaton" -ForegroundColor Green
}

# --- 2. Kaapeli puhelimeen ---
$ok = Odota "2) Irrota kaapeli tabletista ja kytke se PUHELIMEEN. Avaa puhelimen lukitus ja salli USB-virheenkorjaus..." {
    @(UsbLaitteet | Where-Object { -not (OnTabletti $_) }).Count -ge 1 -and (Laitteet) -contains $langaton
}
if (-not $ok) {
    Write-Host "VIRHE: puhelinta ei löytynyt kaapelilla, tai tabletin langaton yhteys katkesi." -ForegroundColor Yellow
    & $adb devices -l
    exit 1
}
$puhelin = @(UsbLaitteet | Where-Object { -not (OnTabletti $_) })[0]
Write-Host "Puhelin kaapelilla: $(Malli $puhelin) ($puhelin)" -ForegroundColor Green
Write-Host "Tabletti langattomasti: $(Malli $langaton) ($langaton)" -ForegroundColor Green
if (@(Laitteet).Count -ne 2) {
    Write-Host "VIRHE: yhteydessä pitää olla täsmälleen kaksi laitetta:" -ForegroundColor Yellow
    & $adb devices -l
    exit 1
}

# --- 3. Testi ---
if ($eiTestia) { Write-Host "Laitteet valmiina. Testiä ei ajettu (-eiTestia)."; exit 0 }
$aja = Join-Path $PSScriptRoot 'aja-aikapolku.ps1'
$args2 = @('-ExecutionPolicy', 'Bypass', '-File', $aja, '-kaksiLaitetta')
if ($branch) { $args2 += @('-branch', $branch) }
Write-Host "3) Käynnistetään kahden laitteen testi..." -ForegroundColor Cyan
& powershell @args2
exit $LASTEXITCODE
