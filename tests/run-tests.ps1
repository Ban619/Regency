$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$runRoot = Join-Path ([System.IO.Path]::GetTempPath()) (
    "regency-tests-" + [guid]::NewGuid().ToString("N"))
$testClasses = Join-Path $runRoot "classes"
$staging = Join-Path $runRoot "staging"
$accountAlias = Join-Path $staging "account-alias"
$rbacAlias = Join-Path $staging "rbac-alias"

function Invoke-JavaTest {
    param(
        [string]$Name,
        [string]$ClassPath,
        [string[]]$Arguments = @()
    )

    Write-Host "==== $Name ===="
    & java "-Djava.awt.headless=true" -cp $ClassPath $Name @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Test $Name failed with exit code $LASTEXITCODE."
    }
}

Push-Location $projectRoot
try {
    New-Item -ItemType Directory -Force $testClasses, $accountAlias, $rbacAlias | Out-Null

    & java Portal.java --compile-only
    if ($LASTEXITCODE -ne 0) {
        throw "Application compilation failed with exit code $LASTEXITCODE."
    }

    $applicationClasses = Join-Path $projectRoot "build\classes"
    $testSources = Get-ChildItem (Join-Path $projectRoot "tests") -Recurse -Filter "*.java" |
        Where-Object { $_.Name -notin @("rbac.java", "acc-servicetestingsss.java") } |
        ForEach-Object { $_.FullName }

    & javac --release 17 -encoding UTF-8 -cp $applicationClasses -d $testClasses @testSources
    if ($LASTEXITCODE -ne 0) {
        throw "Regression test compilation failed with exit code $LASTEXITCODE."
    }

    $classPath = "$applicationClasses;$testClasses"
    $testNames = @(
        "AdminFeaturesIntegrationTest",
        "AppointmentUiSelectionTest",
        "AssistantUiTest",
        "AuthRbacIntegrationTest",
        "BarangaysDirectoryTest",
        "DashboardPendingSummaryTest",
        "DemoDataSeedTest",
        "DocumentReviewToggleTest",
        "GuestRequestMonitoringTest",
        "GuestRequestTrackingCodeCopyTest",
        "MembershipApplicationReferenceCopyTest",
        "PublicReportMemberInboxTest",
        "PublicReportLocationComboTest",
        "ReportReferenceCopyTest",
        "RequestWorkflowIntegrationTest",
        "ServiceRequestUiTest",
        "TaskCrudUiTest",
        "ActivityLogDateRangeTest"
    )

    foreach ($testName in $testNames) {
        if ($testName -eq "AuthRbacIntegrationTest") {
            $accountFile = Join-Path $runRoot "rbac-accounts.db"
            Invoke-JavaTest $testName $classPath @($accountFile)
        } else {
            Invoke-JavaTest $testName $classPath
        }
    }

    $accountAliasSource = Join-Path $PSScriptRoot "checkinggg\acc-servicetestingsss.java"
    $accountAliasFile = Join-Path $accountAlias "AccountServiceTest.java"
    Copy-Item -LiteralPath $accountAliasSource -Destination $accountAliasFile
    & javac --release 17 -encoding UTF-8 -cp $classPath -d $accountAlias $accountAliasFile
    if ($LASTEXITCODE -ne 0) {
        throw "Legacy account test compilation failed with exit code $LASTEXITCODE."
    }
    $accountClassPath = "$accountAlias;$classPath"
    Invoke-JavaTest "AccountServiceTest" $accountClassPath @(
        (Join-Path $runRoot "account-service-accounts.db"))

    $rbacAliasSource = Join-Path $PSScriptRoot "auth-check\rbac.java"
    $rbacAliasFile = Join-Path $rbacAlias "AuthRbacIntegrationTest.java"
    Copy-Item -LiteralPath $rbacAliasSource -Destination $rbacAliasFile
    & javac --release 17 -encoding UTF-8 -cp $classPath -d $rbacAlias $rbacAliasFile
    if ($LASTEXITCODE -ne 0) {
        throw "Legacy RBAC test compilation failed with exit code $LASTEXITCODE."
    }
    $rbacClassPath = "$rbacAlias;$classPath"
    Invoke-JavaTest "AuthRbacIntegrationTest" $rbacClassPath @(
        (Join-Path $runRoot "legacy-rbac-accounts.db"))

    Write-Host "PASS: application compilation and $($testNames.Count + 2) test runs."
} finally {
    Pop-Location
    if (Test-Path -LiteralPath $runRoot) {
        Remove-Item -LiteralPath $runRoot -Recurse -Force
    }
}
