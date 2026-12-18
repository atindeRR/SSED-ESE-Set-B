# Final submission checklist

Student: Nirmal Singh — 202401100400130

- [x] Fork URL: https://github.com/itsapexdanav/SSED-ESE-Set-B
- [x] Source code, Dockerfiles, Kubernetes YAML and monitoring configuration.
- [x] Both application images pushed and registry digests verified.
- [x] Running application, persistent MySQL and successful demo orders verified.
- [x] Actual metrics, Prometheus target UP and all three query results.
- [x] Four-panel Grafana dashboard, actual JSON export and genuine screenshots.
- [x] Grafana latency alert configuration and actual Firing demonstration.
- [x] Complete README setup instructions, local URLs and verification commands.
- [x] Full requirement-by-requirement audit in REQUIREMENTS.md.
- [x] PR description includes student name, roll number and deployment details.
- [ ] Push reviewed commits to the fork (GitHub authentication pending).
- [ ] Create and verify mandatory PR to atindeRR/SSED-ESE-Set-B, base master.
- [ ] Record actual PR URL here.
- [ ] Student uploads fork URL, PR URL, source/configuration, README and
      screenshots/evidence to Moodle.

PR URL: pending GitHub authentication and creation. A compare URL is not a PR.

Application URL: http://localhost:30080
Prometheus: http://localhost:19090
Grafana: http://localhost:13000

These are local deployment addresses, not internet-accessible hosted URLs.

If GitHub integration cannot be connected, authenticate locally and run:

~~~powershell
git credential-manager github login --username itsapexdanav --device
git push -u origin ese/nirmal-singh-food-ordering
~~~

Then create a PR in the instructor repository with base master and head
itsapexdanav:ese/nirmal-singh-food-ordering, using PR-BODY.md as the description.
Verify the resulting PR exists and record its actual URL. The examiner requires
a valid PR; the examination submission remains incomplete until this is done.

Before uploading, exclude .runtime/, .env, node_modules/, .m2/, target/ and
dist/. Never submit generated passwords, kubeconfig, registry tokens or GitHub
credentials. All intended evidence is under evidence/.
