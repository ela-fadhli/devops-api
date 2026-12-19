# Report

Final report (2 pages): architecture, tools, CI/CD, observability, security, Kubernetes setup, lessons learned.

- `report.pdf`: the report
- `report.tex`: its source

Build (TeX Live with `latexmk`):

```bash
latexmk -pdf report.tex
latexmk -c   # remove build files
```
