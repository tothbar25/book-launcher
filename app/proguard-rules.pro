# v124: R8 shrink/optimise without obfuscation, so
# diagnostics stack traces stay readable and any
# name-based lookup keeps working exactly as before.
-dontobfuscate
# Manifest components, Compose and Billing ship their
# own consumer rules; nothing here is reached only
# by reflection (audited v124).
