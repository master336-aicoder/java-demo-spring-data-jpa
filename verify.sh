#!/usr/bin/env bash
# Spring Data JPA HTTP 冒烟验证（默认 MySQL profile，端口 8081）
set -euo pipefail
BASE="${BASE:-http://127.0.0.1:8081/api/users}"

echo "===== 0. 等待应用就绪 ====="
for i in $(seq 1 30); do
  code=$(curl -s -m 2 -o /dev/null -w "%{http_code}" "$BASE" 2>/dev/null || true)
  [ "$code" = "200" ] && break
  sleep 1
done
echo "HTTP=$code"

echo
echo "===== 1. 新增用户（审计字段 + 乐观锁版本）====="
curl -s -X POST "$BASE?username=verify_user&age=33&status=ACTIVE"
echo

echo "===== 2. 派生查询 ====="
curl -s "$BASE/by-name?username=verify_user"
echo

echo "===== 3. JPQL 查询 ====="
curl -s "$BASE/jpql?age=30"
echo

echo "===== 4. 原生 SQL 查询 ====="
curl -s "$BASE/native?keyword=verify"
echo

echo "===== 5. 接口投影 ====="
curl -s "$BASE/summary?status=ACTIVE"
echo

echo "===== 6. Specification 动态查询 ====="
curl -s "$BASE/dynamic?minAge=30&status=ACTIVE"
echo

echo "===== 7. 分页排序 ====="
curl -s "$BASE/page?page=0&size=2"
echo

echo "===== 8. 分组统计 ====="
curl -s "$BASE/stats"
echo

echo
echo "===== 9. JPA vs JdbcTemplate 对比 ====="
CMP="${BASE%/users}/compare"
echo "-- 分组统计 --"; curl -s "$CMP/stats"; echo
echo "-- 接口投影 --"; curl -s "$CMP/projection?status=ACTIVE"; echo
echo "-- 分页（方言差异） --"; curl -s "$CMP/page?offset=0&size=2"; echo
