# Build the mod on GitHub (step by step)

You do not need to install Java or Gradle. GitHub builds the JAR for you.

## 1. Create a GitHub account and repository

1. Sign up at <https://github.com> (free).
2. Click **+ → New repository**.
3. Name it `mon-client`, choose **Public** (or Private), and **do not** tick "Add a README".
4. Click **Create repository**.

## 2. Upload the project

Unzip `mon-client.zip` on your computer. You should see `build.gradle`, `gradlew`, `src`, `.github`, and so on
directly inside the folder.

### Option A: with Git (most reliable, keeps hidden folders)

```bash
cd mon-client
git init
git add .
git commit -m "Initial commit"
git branch -M main
git remote add origin https://github.com/YOUR_GITHUB_NAME/mon-client.git
git push -u origin main
```

### Option B: in the browser

1. On the new repository page click **uploading an existing file**.
2. Drag the **contents** of the `mon-client` folder (not the folder itself) into the page.
3. **Check that `.github` was included.** Some systems hide folders starting with a dot and the browser skips them.
   If `.github/workflows/build.yml` is missing, click **Add file → Create new file**, type
   `.github/workflows/build.yml` as the name, and paste the file contents from the zip.
   Do the same for `release.yml` if you want releases.
4. Click **Commit changes**.

Make sure `gradle/wrapper/gradle-wrapper.jar` is in the repository. If it is missing the build fails with
"Could not find or load main class org.gradle.wrapper.GradleWrapperMain".

## 3. Watch the build

1. Open the **Actions** tab of your repository.
2. If GitHub asks you to enable workflows, click **I understand my workflows, go ahead and enable them**.
3. Open the newest run called **build**. A green tick means it worked; a red cross means it failed.
   The first build takes several minutes because Gradle downloads Minecraft.

## 4. Download the JAR

1. Open the finished run and scroll to **Artifacts**.
2. Download **mon-client-jar** (a zip).
3. Unzip it. Use `mon-client-0.1.0.jar`. Do **not** use the `-sources` file.

## 5. Install it

1. Install Fabric Loader for Minecraft 1.21.11 from <https://fabricmc.net/use/installer/>.
2. Put **Fabric API** for 1.21.11 (<https://modrinth.com/mod/fabric-api>) and `mon-client-0.1.0.jar` into
   `.minecraft/mods`.
3. Start the Fabric 1.21.11 profile and press **Right Shift** in game.

## 6. Publish a release (optional)

1. Open **Releases → Draft a new release**.
2. Click **Choose a tag**, type `v0.1.0`, and choose **Create new tag**, then publish.
   (Or from Git: `git tag v0.1.0 && git push origin v0.1.0`.)
3. The **release** workflow builds the mod and attaches the JAR to the release automatically.

## If the build fails

1. Click the red run, then the failed **Build and test** step.
2. Look for lines starting with `error:` (they show a file name and line number).
3. Copy those lines and send them back to me. The most likely cause is a Minecraft 1.21.11 method name that differs
   from what the code expects, which is a quick fix.

Common problems are listed in [TROUBLESHOOTING.md](TROUBLESHOOTING.md).

## Changing versions later

All versions are in `gradle.properties`. Look up current values at <https://fabricmc.net/develop> and change
`minecraft_version`, `yarn_mappings`, `loader_version` and `fabric_api_version` together.
