package com.photobooth.app.data.db;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile MediaItemDao _mediaItemDao;

  private volatile PhotoTemplateDao _photoTemplateDao;

  private volatile BoothSessionDao _boothSessionDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(5) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `media_items` (`id` TEXT NOT NULL, `filePath` TEXT NOT NULL, `thumbnailPath` TEXT, `captureMode` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `groupId` TEXT NOT NULL, `isRawCapture` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `photo_templates` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `captureCount` INTEGER NOT NULL, `countdownSeconds` INTEGER NOT NULL, `layoutJson` TEXT NOT NULL, `frameOverlayJson` TEXT, `backgroundUri` TEXT, `canvasWidth` INTEGER NOT NULL, `canvasHeight` INTEGER NOT NULL, `frameOnTop` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `booth_sessions` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `clientName` TEXT NOT NULL, `templateId` TEXT, `enableCollage` INTEGER NOT NULL, `enableGif` INTEGER NOT NULL, `enableBoomerang` INTEGER NOT NULL, `enableSinglePhoto` INTEGER NOT NULL, `captureCount` INTEGER NOT NULL, `countdownSeconds` INTEGER NOT NULL, `layoutJson` TEXT NOT NULL, `frameOverlayJson` TEXT, `backgroundUri` TEXT, `canvasWidth` INTEGER NOT NULL, `canvasHeight` INTEGER NOT NULL, `frameOnTop` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '58b00a62c8b9797037ca279339389075')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `media_items`");
        db.execSQL("DROP TABLE IF EXISTS `photo_templates`");
        db.execSQL("DROP TABLE IF EXISTS `booth_sessions`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsMediaItems = new HashMap<String, TableInfo.Column>(7);
        _columnsMediaItems.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMediaItems.put("filePath", new TableInfo.Column("filePath", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMediaItems.put("thumbnailPath", new TableInfo.Column("thumbnailPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMediaItems.put("captureMode", new TableInfo.Column("captureMode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMediaItems.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMediaItems.put("groupId", new TableInfo.Column("groupId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMediaItems.put("isRawCapture", new TableInfo.Column("isRawCapture", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysMediaItems = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesMediaItems = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoMediaItems = new TableInfo("media_items", _columnsMediaItems, _foreignKeysMediaItems, _indicesMediaItems);
        final TableInfo _existingMediaItems = TableInfo.read(db, "media_items");
        if (!_infoMediaItems.equals(_existingMediaItems)) {
          return new RoomOpenHelper.ValidationResult(false, "media_items(com.photobooth.app.data.db.MediaItemEntity).\n"
                  + " Expected:\n" + _infoMediaItems + "\n"
                  + " Found:\n" + _existingMediaItems);
        }
        final HashMap<String, TableInfo.Column> _columnsPhotoTemplates = new HashMap<String, TableInfo.Column>(10);
        _columnsPhotoTemplates.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("captureCount", new TableInfo.Column("captureCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("countdownSeconds", new TableInfo.Column("countdownSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("layoutJson", new TableInfo.Column("layoutJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("frameOverlayJson", new TableInfo.Column("frameOverlayJson", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("backgroundUri", new TableInfo.Column("backgroundUri", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("canvasWidth", new TableInfo.Column("canvasWidth", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("canvasHeight", new TableInfo.Column("canvasHeight", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPhotoTemplates.put("frameOnTop", new TableInfo.Column("frameOnTop", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysPhotoTemplates = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesPhotoTemplates = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoPhotoTemplates = new TableInfo("photo_templates", _columnsPhotoTemplates, _foreignKeysPhotoTemplates, _indicesPhotoTemplates);
        final TableInfo _existingPhotoTemplates = TableInfo.read(db, "photo_templates");
        if (!_infoPhotoTemplates.equals(_existingPhotoTemplates)) {
          return new RoomOpenHelper.ValidationResult(false, "photo_templates(com.photobooth.app.data.db.PhotoTemplateEntity).\n"
                  + " Expected:\n" + _infoPhotoTemplates + "\n"
                  + " Found:\n" + _existingPhotoTemplates);
        }
        final HashMap<String, TableInfo.Column> _columnsBoothSessions = new HashMap<String, TableInfo.Column>(16);
        _columnsBoothSessions.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("clientName", new TableInfo.Column("clientName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("templateId", new TableInfo.Column("templateId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("enableCollage", new TableInfo.Column("enableCollage", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("enableGif", new TableInfo.Column("enableGif", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("enableBoomerang", new TableInfo.Column("enableBoomerang", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("enableSinglePhoto", new TableInfo.Column("enableSinglePhoto", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("captureCount", new TableInfo.Column("captureCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("countdownSeconds", new TableInfo.Column("countdownSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("layoutJson", new TableInfo.Column("layoutJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("frameOverlayJson", new TableInfo.Column("frameOverlayJson", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("backgroundUri", new TableInfo.Column("backgroundUri", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("canvasWidth", new TableInfo.Column("canvasWidth", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("canvasHeight", new TableInfo.Column("canvasHeight", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBoothSessions.put("frameOnTop", new TableInfo.Column("frameOnTop", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysBoothSessions = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesBoothSessions = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoBoothSessions = new TableInfo("booth_sessions", _columnsBoothSessions, _foreignKeysBoothSessions, _indicesBoothSessions);
        final TableInfo _existingBoothSessions = TableInfo.read(db, "booth_sessions");
        if (!_infoBoothSessions.equals(_existingBoothSessions)) {
          return new RoomOpenHelper.ValidationResult(false, "booth_sessions(com.photobooth.app.data.db.BoothSessionEntity).\n"
                  + " Expected:\n" + _infoBoothSessions + "\n"
                  + " Found:\n" + _existingBoothSessions);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "58b00a62c8b9797037ca279339389075", "3c39bf86c9099825df5d8832b909b76b");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "media_items","photo_templates","booth_sessions");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `media_items`");
      _db.execSQL("DELETE FROM `photo_templates`");
      _db.execSQL("DELETE FROM `booth_sessions`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(MediaItemDao.class, MediaItemDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(PhotoTemplateDao.class, PhotoTemplateDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(BoothSessionDao.class, BoothSessionDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public MediaItemDao mediaItemDao() {
    if (_mediaItemDao != null) {
      return _mediaItemDao;
    } else {
      synchronized(this) {
        if(_mediaItemDao == null) {
          _mediaItemDao = new MediaItemDao_Impl(this);
        }
        return _mediaItemDao;
      }
    }
  }

  @Override
  public PhotoTemplateDao photoTemplateDao() {
    if (_photoTemplateDao != null) {
      return _photoTemplateDao;
    } else {
      synchronized(this) {
        if(_photoTemplateDao == null) {
          _photoTemplateDao = new PhotoTemplateDao_Impl(this);
        }
        return _photoTemplateDao;
      }
    }
  }

  @Override
  public BoothSessionDao boothSessionDao() {
    if (_boothSessionDao != null) {
      return _boothSessionDao;
    } else {
      synchronized(this) {
        if(_boothSessionDao == null) {
          _boothSessionDao = new BoothSessionDao_Impl(this);
        }
        return _boothSessionDao;
      }
    }
  }
}
