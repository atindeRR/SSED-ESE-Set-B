# Final submission checklist

Student: Nirmal Singh — 202401100400130

- [x] Fork: https://github.com/itsapexdanav/SSED-ESE-Set-B
- [x] Reviewed commits pushed to branch ese/nirmal-singh-food-ordering.
- [x] Mandatory examiner PR created and verified: https://github.com/atindeRR/SSED-ESE-Set-B/pull/15
- [x] PR targets atindeRR/SSED-ESE-Set-B master from the student's fork.
- [x] PR description includes name, university roll number, deployment details,
      application URL and summary of completed tasks.
- [x] Source, Dockerfiles, Kubernetes YAML and monitoring configuration.
- [x] Both application images pushed; remote registry manifests verified.
- [x] Six Pods Running/Ready; persistent MySQL and demo orders verified.
- [x] Actuator metrics, target UP, three exact queries and real output.
- [x] Four-panel Grafana dashboard, actual JSON export and screenshots.
- [x] Grafana latency alert reached Firing after its 2m pending period.
- [x] Demo routes disabled; alert subsequently returned to Normal.
- [x] Original README preserved with complete reproduction instructions.
- [x] Every examination task, marking criterion and deliverable audited.
- [ ] Student uploads the following complete package to Moodle:
      fork URL, PR URL, source/configuration, README and genuine evidence.

Application: http://localhost:30080
Prometheus: http://localhost:19090
Grafana: http://localhost:13000

These are verified local deployment URLs; they require the running cluster
and port forwards and are not public internet endpoints.

The source archive can be produced from the final committed revision:

~~~powershell
git archive --format=zip --output=.runtime/ESE-Set-B-Nirmal-Singh-202401100400130.zip HEAD
~~~

The archive includes committed source, configuration, documentation and evidence.
It excludes ignored passwords, kubeconfig, build caches and runtime tools.
Do not upload .runtime/secrets.env, .env, kubeconfig or authentication tokens.
