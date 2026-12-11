@echo off
cd /d "%~dp0"
where py >nul 2>nul
if %errorlevel%==0 (
  py -3 scripts\catalog\find_reference_photos.py %*
) else (
  python scripts\catalog\find_reference_photos.py %*
)
if exist Photo-Review.html start "" Photo-Review.html
pause
