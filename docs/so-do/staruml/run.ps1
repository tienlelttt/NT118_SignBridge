# Dựng sơ đồ trong StarUML từ spec JSON rồi xuất PNG.
# Dùng: powershell -File run.ps1 -Spec spec.json -Mdj out.mdj -ImgDir thu_muc_anh
param([string]$Spec, [string]$Mdj, [string]$ImgDir)
$ErrorActionPreference = "Stop"
$exe = "C:\Program Files\StarUML\StarUML.exe"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$base = Join-Path $here "base.mdj"

$p = Start-Process -FilePath $exe -WorkingDirectory $here -PassThru -Wait `
  -ArgumentList @("exec", "`"$base`"", "--command=signbridge:build", "--arg=`"$Spec`"") `
  -RedirectStandardOutput (Join-Path $here "build.log") -RedirectStandardError (Join-Path $here "build.err")
Get-Content (Join-Path $here "build.log")
if (-not (Test-Path $Mdj)) { throw "Không tạo được $Mdj" }

New-Item -ItemType Directory -Force $ImgDir | Out-Null
$tpl = (Join-Path $ImgDir "<%=element.name%>.png")
$p = Start-Process -FilePath $exe -WorkingDirectory $here -PassThru -Wait `
  -ArgumentList @("image", "`"$Mdj`"", "-f", "png", "-s", "@Diagram", "-o", "`"$tpl`"") `
  -RedirectStandardOutput (Join-Path $here "image.log") -RedirectStandardError (Join-Path $here "image.err")
Get-Content (Join-Path $here "image.log") | Select-Object -Last 3
