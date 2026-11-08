@echo off
chcp 65001 >nul
REM 在 csgo 服务器上执行，执行前设置 DB_USERNAME、DB_PASSWORD、DB_NAME 环境变量
if "%DB_USERNAME%"=="" set DB_USERNAME=root
if "%DB_NAME%"=="" set DB_NAME=csgo_trading
if "%DB_PASSWORD%"=="" (
  echo 请先设置 DB_PASSWORD 环境变量
  exit /b 1
)
set MYSQL_CMD=docker exec -i mysql-mysql-1 mysql -u%DB_USERNAME% -p%DB_PASSWORD% %DB_NAME%
set SQL_DIR=%~dp0

echo [1/27] 二级分类...
%MYSQL_CMD% < "%SQL_DIR%02_item_category_l2.sql"
if errorlevel 1 goto err

for %%f in ("%SQL_DIR%03_market_item_part*.sql") do (
  echo 导入 %%~nxf ...
  %MYSQL_CMD% < "%%f"
  if errorlevel 1 goto err
)

echo.
echo 完成！验证：
%MYSQL_CMD% -e "SELECT COUNT(*) AS market_item_count FROM market_item; SELECT COUNT(*) AS l2_category_count FROM item_category WHERE level=2;"
goto end

:err
echo 导入失败，请检查错误信息
exit /b 1

:end
