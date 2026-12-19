#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
for f in reports/*.pid; do
 [[ -f $f ]] || continue
 read -r pid svc <"$f"
 if [[ $pid =~ ^[0-9]+$ && -r /proc/$pid/cmdline ]] && tr '\0' ' ' </proc/"$pid"/cmdline | grep -Fq "kubectl --context food-setb -n food-ordering port-forward svc/$svc "; then
 kill "$pid"
 fi
done
