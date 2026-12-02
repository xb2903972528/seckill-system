# 秒杀系统 - 重置演示数据
# 作用：清空秒杀订单 + 把库存恢复成 10 + 清空 Redis 缓存
# 用法：双击 重置数据.cmd，或右键本文件「使用 PowerShell 运行」

$ErrorActionPreference = 'Continue'

$mysql = 'D:\develop\mysql\bin\mysql.exe'
$redis = 'D:\develop\redis\redis-cli.exe'

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "   秒杀系统 - 重置演示数据" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 前置检查
if (-not (Test-Path $mysql)) {
    Write-Host "[错误] 找不到 MySQL：$mysql" -ForegroundColor Red
    Write-Host "       请确认 MySQL 装在 D:\develop\mysql" -ForegroundColor Red
    Read-Host "按回车退出"
    exit 1
}
if (-not (Test-Path $redis)) {
    Write-Host "[错误] 找不到 Redis：$redis" -ForegroundColor Red
    Read-Host "按回车退出"
    exit 1
}

Write-Host "[1/4] 清空秒杀订单..." -NoNewline
& $mysql -u root -p123456 -e "use seckill; DELETE FROM t_seckill_order WHERE seckill_id=1;" 2>$null
if ($LASTEXITCODE -eq 0) { Write-Host " [OK]" -ForegroundColor Green } else { Write-Host " [失败] MySQL 连不上" -ForegroundColor Red }

Write-Host "[2/4] 把库存恢复成 10..." -NoNewline
& $mysql -u root -p123456 -e "use seckill; UPDATE t_seckill_product SET stock=10 WHERE id=1;" 2>$null
if ($LASTEXITCODE -eq 0) { Write-Host " [OK]" -ForegroundColor Green } else { Write-Host " [失败]" -ForegroundColor Red }

Write-Host "[3/4] 清空 Redis 缓存..." -NoNewline
& $redis del seckill:stock:1 seckill:users:1 2>&1 | Out-Null
Write-Host " [OK]" -ForegroundColor Green

Write-Host ""
Write-Host "[4/4] 当前数据状态：" -ForegroundColor Cyan
& $mysql -u root -p123456 -e "use seckill; SELECT stock AS stock_now FROM t_seckill_product WHERE id=1; SELECT COUNT(*) AS order_count FROM t_seckill_order WHERE seckill_id=1;" 2>$null

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  重置完成！" -ForegroundColor Green
Write-Host ""
Write-Host "  下一步在 IDEA 里按顺序点："
Write-Host "    1. 第 5 个  登录"
Write-Host "    2. 第 7 个  预热"
Write-Host "    3. 第 8 个  秒杀"
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Read-Host "按回车关闭"