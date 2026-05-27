# Data Safety Draft

Use these notes when filling Google Play Console's Data safety form.

## Data Collection
FileWorld does not collect, transmit, sell, or share user data in the current build.

## File Handling
Users choose files through Android's system file picker or share sheet. FileWorld reads only the selected file URIs for the requested local operation.

## Storage
Generated outputs are saved in FileWorld's app-scoped external files directory. The app does not request `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, contacts, location, camera, microphone, or account permissions.

## Network
The current build does not declare Internet access and does not upload files.

## Encryption
No data is transmitted. Local output encryption is not enabled in this build.

## Deletion
Users can remove files from the in-app queue. App-scoped output files are deleted when the app is uninstalled, and can also be removed from Android system storage settings.
