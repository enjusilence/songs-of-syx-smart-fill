# Publishing Smart Fill

The content for Steam subscribers is the **dist/Smart Fill** directory itself,
not the zip archive and not its parent. It contains only the original mod JAR,
metadata and MIT license. The preview and editable Workshop description are
separate. No game files or Java runtime are distributed.

## First upload

1. Run `build.ps1` from the repository root with Java 21 and the matching
   installed Songs of Syx JAR. Verify that both test suites pass.
2. Run `workshop/make-preview.ps1` and `workshop/prepare-upload.ps1`.
   The latter generates `dist/smart-fill.vdf` with private visibility.
3. Install SteamCMD from Valve's official page
   (https://developer.valvesoftware.com/wiki/SteamCMD), or use the official
   Songs of Syx Workshop Uploader from Steam's Tools or official Discord.
4. In SteamCMD, sign in directly to your Steam account with `login YOUR_ACCOUNT`.
   Complete Steam Guard yourself. Do not copy a password, token or Steam Guard
   code into a script or message.
5. Paste the `workshop_build_item` command printed by prepare-upload.ps1
   into SteamCMD. A successful upload updates the VDF with the Workshop item ID.
6. Visit the generated Workshop item, paste `description.bbcode` into its
   description and add actual gameplay screenshots if desired. Review and
   accept any required Workshop legal agreement yourself.
7. Test subscription and installation with development editions disabled.
   Once the item works, set the Workshop item's visibility to Public.

For the official graphical uploader, use the same content directory and
`dist/preview.png` instead of SteamCMD. The first upload should remain private
until the downloadable package has been tested.

## Updating

Build the release with `./build.ps1` without `-Dev`. Save the patch notes as
`workshop/<version>.txt` using the version in the release metadata. Run the
following from the repository root to prepare the local update file.

```powershell
$metadata = Get-Content './dist/Smart Fill/_Info.txt' -Raw -ErrorAction Stop
if ($metadata -notmatch '(?m)^VERSION:\s*"(\d+\.\d+\.\d+)"') { throw 'Missing release version' }
$version = $Matches[1]
$notes = (Get-Content "./workshop/$version.txt" -Raw -Encoding utf8 -ErrorAction Stop).Trim()
./workshop/prepare-update.ps1 -PublishedFileId 3857460739 -ChangeNote $notes
```

When publishing, paste the printed `workshop_build_item` command into SteamCMD after signing in.
Update the Workshop description separately using `workshop/description.bbcode`.
The update VDF contains only the existing item ID, content folder and change
note. It does not change the existing item's title, description, preview or
visibility. Never use ID zero or the DEV package for a public update.
Do not include staging configs, source archives, JDK, game files or other
development directories in the content directory.
