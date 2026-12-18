source lab/env.sh
read_order() {
 k exec deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -Nse "SELECT id FROM demo_orders ORDER BY id LIMIT 1"'
}
k get pods -l app=mysql
before=$(read_order)
[[ $before == FOOD-* ]]
echo "Before: $before"
k rollout restart deploy/mysql
k rollout status deploy/mysql --timeout=240s
k get pods -l app=mysql
after=$(read_order)
echo "After:  $after"
test "$before" = "$after"
echo 'PASS: same order after pod replacement'
