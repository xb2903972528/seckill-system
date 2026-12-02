@echo off
chcp 936 >nul
title Reset Demo Data

echo ========================================
echo    秒杀系统 - 重置演示数据
echo ========================================
echo.

echo [1/4] 清空秒杀订单...
"D:\develop\mysql\bin\mysql.exe" -u root -p123456 -e "use seckill; DELETE FROM t_seckill_order WHERE seckill_id=1;" 2>nul
echo   [OK] 订单已清空
echo.

echo [2/4] 把库存恢复成 10...
"D:\develop\mysql\bin\mysql.exe" -u root -p123456 -e "use seckill; UPDATE t_seckill_product SET stock=10 WHERE id=1;" 2>nul
echo   [OK] 库存已恢复
echo.

echo [3/4] 清空 Redis 缓存...
"D:\develop\redis\redis-cli.exe" del seckill:stock:1 seckill:users:1 >nul 2>&1
echo   [OK] Redis 缓存已清空
echo.

echo [4/4] 当前数据状态:
"D:\develop\mysql\bin\mysql.exe" -u root -p123456 -e "use seckill; SELECT stock AS stock_now FROM t_seckill_product WHERE id=1; SELECT COUNT(*) AS order_count FROM t_seckill_order WHERE seckill_id=1;" 2>nul
echo.

echo ========================================
echo  重置完成!
echo.
echo  下一步在 IDEA 里按顺序点:
echo    1. 第 5 个  登录
echo    2. 第 7 个  预热
echo    3. 第 8 个  秒杀
echo ========================================
echo.
pause