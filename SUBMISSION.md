# Submit Set B

The solution branch starts at the default branch of [the Set B fork](https://github.com/aditiverma05/SSED-ESE-Set-B). The starter snapshot from the extracted ZIP is excluded. The deployment directory remains D:\ese\SSED-ESE-Set-B-master. Keep its private .env there.

## Push from PowerShell

```powershell
$env:TEMP='D:\ese\tmp'
$env:TMP=$env:TEMP
$env:GIT_CONFIG_GLOBAL='D:\ese\setb.gitconfig'
Set-Location D:\ese\SSED-ESE-Set-B-fork
git status --short --branch
git diff --stat origin/HEAD...HEAD
git push -u origin solution
```

## Open the pull request

Open [the comparison](https://github.com/atindeRR/SSED-ESE-Set-B/compare/master...aditiverma05:solution?expand=1). Check the base is the default branch of **atindeRR/SSED-ESE-Set-B** and the head is **aditiverma05:solution**. Review Files changed and select **Create pull request**.

Use **Set B — Food Ordering deployment and monitoring | Aditi Verma (202401100400014)** as the title. Paste the contents of PR_DESCRIPTION.md as the body. Copy the PR URL after creating it.

Submit the fork URL, PR URL and D:\ese\SetB-submission.zip on Moodle. The archive contains committed source, manifests, README and evidence. Never attach .env.
