# Static analysis reports (before / after refactoring)

| Tool | Before | After |
|------|--------|-------|
| Checkstyle (Google Checks) | [checkstyle_before.png](checkstyle_before.png) – 2,481 items | [checkstyle_after.png](checkstyle_after.png) – 2,526 items |
| PMD 7.7.0 | [pmd_before.png](pmd_before.png), [pmd_before_report.png](pmd_before_report.png) – 790 | [pmd_after.png](pmd_after.png) – 793 |
| SpotBugs 4.8.6 | [spotbugs_before.png](spotbugs_before.png) – 22 | [spotbugs_after.png](spotbugs_after.png) – 22 |

Full HTML reports can be generated again with `./gradlew :app:pmdMain` and `./gradlew :app:spotbugsDebug`.
