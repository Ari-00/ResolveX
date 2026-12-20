$ErrorActionPreference="Stop"
$path=(Resolve-Path docs/reports/ResolveX-Test-and-Performance-Report.docx).Path
$word=New-Object -ComObject Word.Application
$word.Visible=$false
try {
 $doc=$word.Documents.Open($path,$false,$true)
 $doc.ExportAsFixedFormat([IO.Path]::ChangeExtension($path,"pdf"),17)
 $doc.Close(0)
} finally {$word.Quit()}
