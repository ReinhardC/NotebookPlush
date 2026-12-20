# Release builds are shrunk. The libraries that need rules bring their own: the editor's
# highlighting (its grammar and theme models, read by name), the image loader, the coroutines.
#
# If something breaks under shrinking, add the narrowest rule that fixes it here. A build to
# try on a device before publishing: gradlew :androidApp:assembleTrial

# Kept so a crash report still names the line it came from.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
