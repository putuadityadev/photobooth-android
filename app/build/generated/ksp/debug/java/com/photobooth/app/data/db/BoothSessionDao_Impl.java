package com.photobooth.app.data.db;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class BoothSessionDao_Impl implements BoothSessionDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<BoothSessionEntity> __insertionAdapterOfBoothSessionEntity;

  private final SharedSQLiteStatement __preparedStmtOfDelete;

  public BoothSessionDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfBoothSessionEntity = new EntityInsertionAdapter<BoothSessionEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `booth_sessions` (`id`,`name`,`clientName`,`templateId`,`enableCollage`,`enableGif`,`enableBoomerang`,`enableSinglePhoto`,`captureCount`,`countdownSeconds`,`layoutJson`,`frameOverlayJson`,`backgroundUri`,`canvasWidth`,`canvasHeight`,`frameOnTop`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final BoothSessionEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getClientName());
        if (entity.getTemplateId() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getTemplateId());
        }
        statement.bindLong(5, entity.getEnableCollage());
        statement.bindLong(6, entity.getEnableGif());
        statement.bindLong(7, entity.getEnableBoomerang());
        statement.bindLong(8, entity.getEnableSinglePhoto());
        statement.bindLong(9, entity.getCaptureCount());
        statement.bindLong(10, entity.getCountdownSeconds());
        statement.bindString(11, entity.getLayoutJson());
        if (entity.getFrameOverlayJson() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getFrameOverlayJson());
        }
        if (entity.getBackgroundUri() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getBackgroundUri());
        }
        statement.bindLong(14, entity.getCanvasWidth());
        statement.bindLong(15, entity.getCanvasHeight());
        statement.bindLong(16, entity.getFrameOnTop());
      }
    };
    this.__preparedStmtOfDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM booth_sessions WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final BoothSessionEntity session,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfBoothSessionEntity.insert(session);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final String id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDelete.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDelete.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<BoothSessionEntity>> getAllSessions() {
    final String _sql = "SELECT * FROM booth_sessions ORDER BY rowid DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"booth_sessions"}, new Callable<List<BoothSessionEntity>>() {
      @Override
      @NonNull
      public List<BoothSessionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfClientName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientName");
          final int _cursorIndexOfTemplateId = CursorUtil.getColumnIndexOrThrow(_cursor, "templateId");
          final int _cursorIndexOfEnableCollage = CursorUtil.getColumnIndexOrThrow(_cursor, "enableCollage");
          final int _cursorIndexOfEnableGif = CursorUtil.getColumnIndexOrThrow(_cursor, "enableGif");
          final int _cursorIndexOfEnableBoomerang = CursorUtil.getColumnIndexOrThrow(_cursor, "enableBoomerang");
          final int _cursorIndexOfEnableSinglePhoto = CursorUtil.getColumnIndexOrThrow(_cursor, "enableSinglePhoto");
          final int _cursorIndexOfCaptureCount = CursorUtil.getColumnIndexOrThrow(_cursor, "captureCount");
          final int _cursorIndexOfCountdownSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "countdownSeconds");
          final int _cursorIndexOfLayoutJson = CursorUtil.getColumnIndexOrThrow(_cursor, "layoutJson");
          final int _cursorIndexOfFrameOverlayJson = CursorUtil.getColumnIndexOrThrow(_cursor, "frameOverlayJson");
          final int _cursorIndexOfBackgroundUri = CursorUtil.getColumnIndexOrThrow(_cursor, "backgroundUri");
          final int _cursorIndexOfCanvasWidth = CursorUtil.getColumnIndexOrThrow(_cursor, "canvasWidth");
          final int _cursorIndexOfCanvasHeight = CursorUtil.getColumnIndexOrThrow(_cursor, "canvasHeight");
          final int _cursorIndexOfFrameOnTop = CursorUtil.getColumnIndexOrThrow(_cursor, "frameOnTop");
          final List<BoothSessionEntity> _result = new ArrayList<BoothSessionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BoothSessionEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpClientName;
            _tmpClientName = _cursor.getString(_cursorIndexOfClientName);
            final String _tmpTemplateId;
            if (_cursor.isNull(_cursorIndexOfTemplateId)) {
              _tmpTemplateId = null;
            } else {
              _tmpTemplateId = _cursor.getString(_cursorIndexOfTemplateId);
            }
            final int _tmpEnableCollage;
            _tmpEnableCollage = _cursor.getInt(_cursorIndexOfEnableCollage);
            final int _tmpEnableGif;
            _tmpEnableGif = _cursor.getInt(_cursorIndexOfEnableGif);
            final int _tmpEnableBoomerang;
            _tmpEnableBoomerang = _cursor.getInt(_cursorIndexOfEnableBoomerang);
            final int _tmpEnableSinglePhoto;
            _tmpEnableSinglePhoto = _cursor.getInt(_cursorIndexOfEnableSinglePhoto);
            final int _tmpCaptureCount;
            _tmpCaptureCount = _cursor.getInt(_cursorIndexOfCaptureCount);
            final int _tmpCountdownSeconds;
            _tmpCountdownSeconds = _cursor.getInt(_cursorIndexOfCountdownSeconds);
            final String _tmpLayoutJson;
            _tmpLayoutJson = _cursor.getString(_cursorIndexOfLayoutJson);
            final String _tmpFrameOverlayJson;
            if (_cursor.isNull(_cursorIndexOfFrameOverlayJson)) {
              _tmpFrameOverlayJson = null;
            } else {
              _tmpFrameOverlayJson = _cursor.getString(_cursorIndexOfFrameOverlayJson);
            }
            final String _tmpBackgroundUri;
            if (_cursor.isNull(_cursorIndexOfBackgroundUri)) {
              _tmpBackgroundUri = null;
            } else {
              _tmpBackgroundUri = _cursor.getString(_cursorIndexOfBackgroundUri);
            }
            final int _tmpCanvasWidth;
            _tmpCanvasWidth = _cursor.getInt(_cursorIndexOfCanvasWidth);
            final int _tmpCanvasHeight;
            _tmpCanvasHeight = _cursor.getInt(_cursorIndexOfCanvasHeight);
            final int _tmpFrameOnTop;
            _tmpFrameOnTop = _cursor.getInt(_cursorIndexOfFrameOnTop);
            _item = new BoothSessionEntity(_tmpId,_tmpName,_tmpClientName,_tmpTemplateId,_tmpEnableCollage,_tmpEnableGif,_tmpEnableBoomerang,_tmpEnableSinglePhoto,_tmpCaptureCount,_tmpCountdownSeconds,_tmpLayoutJson,_tmpFrameOverlayJson,_tmpBackgroundUri,_tmpCanvasWidth,_tmpCanvasHeight,_tmpFrameOnTop);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getById(final String id,
      final Continuation<? super BoothSessionEntity> $completion) {
    final String _sql = "SELECT * FROM booth_sessions WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<BoothSessionEntity>() {
      @Override
      @Nullable
      public BoothSessionEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfClientName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientName");
          final int _cursorIndexOfTemplateId = CursorUtil.getColumnIndexOrThrow(_cursor, "templateId");
          final int _cursorIndexOfEnableCollage = CursorUtil.getColumnIndexOrThrow(_cursor, "enableCollage");
          final int _cursorIndexOfEnableGif = CursorUtil.getColumnIndexOrThrow(_cursor, "enableGif");
          final int _cursorIndexOfEnableBoomerang = CursorUtil.getColumnIndexOrThrow(_cursor, "enableBoomerang");
          final int _cursorIndexOfEnableSinglePhoto = CursorUtil.getColumnIndexOrThrow(_cursor, "enableSinglePhoto");
          final int _cursorIndexOfCaptureCount = CursorUtil.getColumnIndexOrThrow(_cursor, "captureCount");
          final int _cursorIndexOfCountdownSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "countdownSeconds");
          final int _cursorIndexOfLayoutJson = CursorUtil.getColumnIndexOrThrow(_cursor, "layoutJson");
          final int _cursorIndexOfFrameOverlayJson = CursorUtil.getColumnIndexOrThrow(_cursor, "frameOverlayJson");
          final int _cursorIndexOfBackgroundUri = CursorUtil.getColumnIndexOrThrow(_cursor, "backgroundUri");
          final int _cursorIndexOfCanvasWidth = CursorUtil.getColumnIndexOrThrow(_cursor, "canvasWidth");
          final int _cursorIndexOfCanvasHeight = CursorUtil.getColumnIndexOrThrow(_cursor, "canvasHeight");
          final int _cursorIndexOfFrameOnTop = CursorUtil.getColumnIndexOrThrow(_cursor, "frameOnTop");
          final BoothSessionEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpClientName;
            _tmpClientName = _cursor.getString(_cursorIndexOfClientName);
            final String _tmpTemplateId;
            if (_cursor.isNull(_cursorIndexOfTemplateId)) {
              _tmpTemplateId = null;
            } else {
              _tmpTemplateId = _cursor.getString(_cursorIndexOfTemplateId);
            }
            final int _tmpEnableCollage;
            _tmpEnableCollage = _cursor.getInt(_cursorIndexOfEnableCollage);
            final int _tmpEnableGif;
            _tmpEnableGif = _cursor.getInt(_cursorIndexOfEnableGif);
            final int _tmpEnableBoomerang;
            _tmpEnableBoomerang = _cursor.getInt(_cursorIndexOfEnableBoomerang);
            final int _tmpEnableSinglePhoto;
            _tmpEnableSinglePhoto = _cursor.getInt(_cursorIndexOfEnableSinglePhoto);
            final int _tmpCaptureCount;
            _tmpCaptureCount = _cursor.getInt(_cursorIndexOfCaptureCount);
            final int _tmpCountdownSeconds;
            _tmpCountdownSeconds = _cursor.getInt(_cursorIndexOfCountdownSeconds);
            final String _tmpLayoutJson;
            _tmpLayoutJson = _cursor.getString(_cursorIndexOfLayoutJson);
            final String _tmpFrameOverlayJson;
            if (_cursor.isNull(_cursorIndexOfFrameOverlayJson)) {
              _tmpFrameOverlayJson = null;
            } else {
              _tmpFrameOverlayJson = _cursor.getString(_cursorIndexOfFrameOverlayJson);
            }
            final String _tmpBackgroundUri;
            if (_cursor.isNull(_cursorIndexOfBackgroundUri)) {
              _tmpBackgroundUri = null;
            } else {
              _tmpBackgroundUri = _cursor.getString(_cursorIndexOfBackgroundUri);
            }
            final int _tmpCanvasWidth;
            _tmpCanvasWidth = _cursor.getInt(_cursorIndexOfCanvasWidth);
            final int _tmpCanvasHeight;
            _tmpCanvasHeight = _cursor.getInt(_cursorIndexOfCanvasHeight);
            final int _tmpFrameOnTop;
            _tmpFrameOnTop = _cursor.getInt(_cursorIndexOfFrameOnTop);
            _result = new BoothSessionEntity(_tmpId,_tmpName,_tmpClientName,_tmpTemplateId,_tmpEnableCollage,_tmpEnableGif,_tmpEnableBoomerang,_tmpEnableSinglePhoto,_tmpCaptureCount,_tmpCountdownSeconds,_tmpLayoutJson,_tmpFrameOverlayJson,_tmpBackgroundUri,_tmpCanvasWidth,_tmpCanvasHeight,_tmpFrameOnTop);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
