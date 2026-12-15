# Script to remove Lombok from Java files

$files = Get-ChildItem -Path "src\main\java" -Filter "*.java" -Recurse | Where-Object {
    (Get-Content $_.FullName -Raw) -match "import lombok"
}

Write-Host "Found $($files.Count) files with Lombok imports"

foreach($file in $files) {
    $content = Get-Content $file.FullName -Raw
    
    # Remove Lombok imports
    $content = $content -replace "import lombok\.[^;]+;(\r?\n)?", ""
    
    # Remove @Data, @Getter, @Setter, @NoArgsConstructor, @AllArgsConstructor, @Builder annotations (stand-alone)
    $content = $content -replace "@(Data|Getter|Setter|NoArgsConstructor|AllArgsConstructor|Builder|RequiredArgsConstructor|Slf4j)(\r?\n)", ""
    
    # Remove @Builder.Default
    $content = $content -replace "@Builder\.Default(\r?\n\s*)", ""
    
    Set-Content -Path $file.FullName -Value $content -NoNewline
    Write-Host "Removed Lombok from: $($file.Name)"
}

Write-Host "Done! Removed Lombok from $($files.Count) files"
