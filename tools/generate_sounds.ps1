$ErrorActionPreference = 'Stop'

$ProjectRoot = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$RawDir = Join-Path $ProjectRoot 'res\raw'
New-Item -ItemType Directory -Force -Path $RawDir | Out-Null

$SampleRate = 22050
$TwoPi = [Math]::PI * 2
$Random = [Random]::new(42)

function New-Samples([double]$Seconds, [scriptblock]$Generator) {
    $Count = [int]($SampleRate * $Seconds)
    $Data = New-Object 'System.Int16[]' $Count
    for ($i = 0; $i -lt $Count; $i++) {
        $t = $i / $SampleRate
        $p = $i / [Math]::Max(1, $Count - 1)
        $value = & $Generator $t $p $i
        $value = [Math]::Max(-1.0, [Math]::Min(1.0, $value))
        $Data[$i] = [int16]($value * 32767)
    }
    return $Data
}

function Write-Wav([string]$Name, [int16[]]$Samples) {
    $Path = Join-Path $RawDir $Name
    $BytesPerSample = 2
    $DataBytes = $Samples.Length * $BytesPerSample
    $Writer = [System.IO.BinaryWriter]::new([System.IO.File]::Open($Path, [System.IO.FileMode]::Create))
    try {
        $Writer.Write([Text.Encoding]::ASCII.GetBytes('RIFF'))
        $Writer.Write([int](36 + $DataBytes))
        $Writer.Write([Text.Encoding]::ASCII.GetBytes('WAVE'))
        $Writer.Write([Text.Encoding]::ASCII.GetBytes('fmt '))
        $Writer.Write([int]16)
        $Writer.Write([int16]1)
        $Writer.Write([int16]1)
        $Writer.Write([int]$SampleRate)
        $Writer.Write([int]($SampleRate * $BytesPerSample))
        $Writer.Write([int16]$BytesPerSample)
        $Writer.Write([int16]16)
        $Writer.Write([Text.Encoding]::ASCII.GetBytes('data'))
        $Writer.Write([int]$DataBytes)
        foreach ($Sample in $Samples) {
            $Writer.Write([int16]$Sample)
        }
    }
    finally {
        $Writer.Dispose()
    }
}

$meowPhase = 0.0
Write-Wav 'cat_meow.wav' (New-Samples 0.72 {
    param($t, $p, $i)
    $freq = 880 - 520 * $p + [Math]::Sin($p * 54) * 36
    $script:meowPhase += $TwoPi * $freq / $SampleRate
    $env = [Math]::Sin([Math]::PI * $p) * (1.0 - $p * 0.18)
    ([Math]::Sin($script:meowPhase) + [Math]::Sin($script:meowPhase * 2.02) * 0.18) * $env * 0.82
})

$barkPhase = 0.0
Write-Wav 'dog_bark.wav' (New-Samples 0.54 {
    param($t, $p, $i)
    $burst = (($t -lt 0.15) -or ($t -gt 0.24 -and $t -lt 0.41))
    if (!$burst) { return 0.0 }
    $local = if ($t -lt 0.15) { $t / 0.15 } else { ($t - 0.24) / 0.17 }
    $freq = 150 + [Math]::Sin($t * 80) * 22
    $script:barkPhase += $TwoPi * $freq / $SampleRate
    $noise = ($Random.NextDouble() * 2 - 1) * 0.45
    $env = [Math]::Sin([Math]::PI * $local) * (1 - $local * 0.2)
    ([Math]::Sin($script:barkPhase) * 0.75 + $noise) * $env * 0.85
})

$mooPhase = 0.0
Write-Wav 'cow_moo.wav' (New-Samples 0.95 {
    param($t, $p, $i)
    $freq = 86 + [Math]::Sin($p * 18) * 13
    $script:mooPhase += $TwoPi * $freq / $SampleRate
    $env = [Math]::Sin([Math]::PI * $p)
    ([Math]::Sin($script:mooPhase) + [Math]::Sin($script:mooPhase * 0.5) * 0.62) * $env * 0.72
})

$chirpPhase = 0.0
Write-Wav 'bird_chirp.wav' (New-Samples 0.48 {
    param($t, $p, $i)
    $slot = ($t * 10) % 1
    $env = if ($slot -lt 0.48) { [Math]::Sin([Math]::PI * $slot / 0.48) } else { 0 }
    $freq = 1280 + [Math]::Sin($t * 90) * 260 + $slot * 450
    $script:chirpPhase += $TwoPi * $freq / $SampleRate
    [Math]::Sin($script:chirpPhase) * $env * 0.78
})

$bleatPhase = 0.0
Write-Wav 'sheep_bleat.wav' (New-Samples 0.74 {
    param($t, $p, $i)
    $freq = 410 + [Math]::Sin($p * 125) * 85
    $script:bleatPhase += $TwoPi * $freq / $SampleRate
    $env = [Math]::Sin([Math]::PI * $p)
    ([Math]::Sin($script:bleatPhase) + [Math]::Sin($p * 180) * 0.22) * $env * 0.76
})

$quackPhase = 0.0
Write-Wav 'duck_quack.wav' (New-Samples 0.46 {
    param($t, $p, $i)
    $freq = 295 - $p * 55 + [Math]::Sin($p * 40) * 25
    $script:quackPhase += $TwoPi * $freq / $SampleRate
    $env = [Math]::Sin([Math]::PI * $p)
    $squareish = if ([Math]::Sin($script:quackPhase) -gt 0) { 1.0 } else { -1.0 }
    $noise = ($Random.NextDouble() * 2 - 1) * 0.22
    ($squareish * 0.68 + $noise) * $env * 0.74
})

Write-Host "Zvireci zvuky hotove: $RawDir"
