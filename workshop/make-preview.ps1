[CmdletBinding()]
param([string]$Out = (Join-Path $PSScriptRoot '../dist/preview.png'))
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$w=1024; $h=576
$bmp=[System.Drawing.Bitmap]::new($w,$h)
$g=[System.Drawing.Graphics]::FromImage($bmp)
function C([string]$color){ [System.Drawing.ColorTranslator]::FromHtml($color) }
function Fill($color,$x,$y,$width,$height){
    $b=[System.Drawing.SolidBrush]::new((C $color)); try {$g.FillRectangle($b,[float]$x,[float]$y,[float]$width,[float]$height)} finally {$b.Dispose()}
}
function Stroke($color,$width,$x1,$y1,$x2,$y2){
    $p=[System.Drawing.Pen]::new((C $color),[float]$width); try {$g.DrawLine($p,[float]$x1,[float]$y1,[float]$x2,[float]$y2)} finally {$p.Dispose()}
}
function Txt($words,$color,$size,$style,$x,$y){
    $f=[System.Drawing.Font]::new('Segoe UI',[float]$size,[System.Drawing.FontStyle]$style,[System.Drawing.GraphicsUnit]::Pixel)
    $b=[System.Drawing.SolidBrush]::new((C $color)); try {$g.DrawString($words,$f,$b,[float]$x,[float]$y)} finally {$f.Dispose();$b.Dispose()}
}
try {
    $g.TextRenderingHint=[System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $g.Clear((C '#182822'))
    Fill '#253930' 24 24 976 528
    Fill '#14241e' 32 32 960 512
    # Original diagram of connected terrain. Not a game screenshot or game artwork.
    $data=@('1110111','1222111','1222211','1122201','1112201','1111101')
    $x0=70;$y0=108;$tile=58
    $rng=[Random]::new(4)
    for($y=0;$y -lt $data.Count;$y++){
      for($x=0;$x -lt $data[$y].Length;$x++){
        $xx=$x0+$x*$tile;$yy=$y0+$y*$tile
        $code=$data[$y][$x]
        $col=switch($code){'0'{'#5c5140'} '1'{'#526245'} '2'{'#3d795c'}}
        Fill $col $xx $yy ($tile-4) ($tile-4)
        for($i=0;$i -lt 7;$i++){
          $dx=$rng.Next(5,45);$dy=$rng.Next(5,45)
          $c=if($code -eq '2'){'#5d9271'}else{'#6b7654'}
          Fill $c ($xx+$dx) ($yy+$dy) 4 4
        }
        if($code -eq '2'){
          $edge='#a4f6c0'; $last=$data[$y].Length-1
          if($x -eq 0 -or $data[$y][$x-1] -ne '2'){Stroke $edge 4 $xx $yy $xx ($yy+$tile-1)}
          if($x -eq $last -or $data[$y][$x+1] -ne '2'){Stroke $edge 4 ($xx+$tile-1) $yy ($xx+$tile-1) ($yy+$tile-1)}
          if($y -eq 0 -or $data[$y-1][$x] -ne '2'){Stroke $edge 4 $xx $yy ($xx+$tile-1) $yy}
          if($y -eq $data.Count-1 -or $data[$y+1][$x] -ne '2'){Stroke $edge 4 $xx ($yy+$tile-1) ($xx+$tile-1) ($yy+$tile-1)}
        }
      }
    }
    # Cursor/anchor on a filled tile, a simple original vector motif.
    $g.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $p=[System.Drawing.Pen]::new((C '#f4e3a9'),5)
    try {$g.DrawEllipse($p, [float]($x0+2*$tile+15),[float]($y0+2*$tile+15),30,30)} finally {$p.Dispose()}
    Stroke '#f4e3a9' 5 ($x0+2*$tile+8) ($y0+2*$tile+30) ($x0+2*$tile+52) ($y0+2*$tile+30)
    Stroke '#f4e3a9' 5 ($x0+2*$tile+30) ($y0+2*$tile+8) ($x0+2*$tile+30) ($y0+2*$tile+52)
    Fill '#a4f6c0' 515 121 72 6
    Txt 'SMART' '#f4efdc' 80 Bold 500 145
    Txt 'FILL' '#a4f6c0' 100 Bold 503 234
    Txt 'Terrain-aware planning' '#d5ddc8' 29 Regular 512 358
    Txt 'A quality-of-life mod for Songs of Syx' '#a9baa9' 21 Regular 512 407
    $path=[IO.Path]::GetFullPath($Out)
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($path)) | Out-Null
    $bmp.Save($path,[System.Drawing.Imaging.ImageFormat]::Png)
    Write-Output $path
} finally {$g.Dispose();$bmp.Dispose()}
