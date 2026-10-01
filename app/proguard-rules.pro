# WorkManager instantiates the worker reflectively from its class name, so R8 must
# not rename or remove it. Room, Compose, DataStore and WorkManager ship their own
# consumer rules for everything else.
-keep class com.timetrace.app.MaintenanceWorker { public <init>(...); }

# Keep entity names readable in release stack traces (cheap, no code retained).
-keepnames class com.timetrace.core.data.local.entity.** { *; }

# Room generates the database implementation by name via reflection.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
