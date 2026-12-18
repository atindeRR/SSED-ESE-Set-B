#!/bin/sh
# A temporary insert trigger affects only the two marker strings below.
set -eu
sql() {
  docker exec -i setb-k3s kubectl -n food-ordering exec -i deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root "$MYSQL_DATABASE"'
}
cleanup() { echo "DROP TRIGGER IF EXISTS setb_latency_test;" | sql; }
post() {
  wget -qO- --header="Content-Type: application/json" --post-data="{\"items\":[\"$1\"]}" http://127.0.0.1:18081/api/orders
  echo
}
cleanup
trap cleanup EXIT
trap 'exit 1' INT TERM
sql <<'SQL'
DELIMITER //
CREATE TRIGGER setb_latency_test BEFORE INSERT ON demo_orders FOR EACH ROW
BEGIN
  IF JSON_UNQUOTE(JSON_EXTRACT(NEW.items, '$[0]')) = 'setb-error' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Controlled monitoring test';
  ELSEIF JSON_UNQUOTE(JSON_EXTRACT(NEW.items, '$[0]')) = 'setb-delay' THEN
    DO SLEEP(1.6);
  END IF;
END//
DELIMITER ;
SQL
date -u
post setb-error || true
sleep 15
post setb-error || true
end=$(( $(date +%s) + 255 ))
while [ "$(date +%s)" -lt "$end" ]; do
  post setb-delay
  wget -qO /dev/null http://127.0.0.1:18081/api/menu
done
date -u
