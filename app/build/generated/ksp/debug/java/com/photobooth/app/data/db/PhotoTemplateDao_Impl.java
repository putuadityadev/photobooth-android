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
public final class PhotoTemplateDao_Impl implements PhotoTemplateDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<PhotoTemplateEntity> __insertionAdapterOfPhotoTemplateEntity;

  private final SharedSQLiteStatement __preparedStmtOfDelete;

  public PhotoTemplateDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfPhotoTemplateEntity = new EntityInsertionAdapter<PhotoTemplateEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `photo_templates` (`id`,`name`,`captureCount`,`countdownSeconds`,`layoutJson`,`frameOverlayJson`,`backgroundUri`,`canvasWidth`,`canvasHeight`,`frameOnTop`) VALUES (?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PhotoTemplateEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindLong(3, entity.getCaptureCount());
        statement.bindLong(4, entity.getCountdownSeconds());
        statement.bindString(5, entity.getLayoutJson());
        if (entity.getFrameOverlayJson() == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.getFrameOverlayJson());
        }
        if (entity.getBackgroundUri() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getBackgroundUri());
        }
        statement.bindLong(8, entity.getCanvasWidth());
        statement.bindLong(9, entity.getCanvasHeight());
        statement.bindLong(10, entity.getFrameOnTop());
      }
    };
    this.__preparedStmtOfDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM photo_templates WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final PhotoTemplateEntity template,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfPhotoTemplateEntity.insert(template);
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
  public Flow<List<PhotoTemplateEntity>> getAllTemplates() {
    final String _sql = "SELECT * FROM photo_templates ORDER BY rowid DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"photo_templates"}, new Callable<List<PhotoTemplateEntity>>() {
      @Override
      @NonNull
      public List<PhotoTemplateEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfCaptureCount = CursorUtil.getColumnIndexOrThrow(_cursor, "captureCount");
          final int _cursorIndexOfCountdownSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "countdownSeconds");
          final int _cursorIndexOfLayoutJson = CursorUtil.getColumnIndexOrThrow(_cursor, "layoutJson");
          final int _cursorIndexOfFrameOverlayJson = CursorUtil.getColumnIndexOrThrow(_cursor, "frameOverlayJson");
          final int _cursorIndexOfBackgroundUri = CursorUtil.getColumnIndexOrThrow(_cursor, "backgroundUri");
          final int _cursorIndexOfCanvasWidth = CursorUtil.getColumnIndexOrThrow(_cursor, "canvasWidth");
          final int _cursorIndexOfCanvasHeight = CursorUtil.getColumnIndexOrThrow(_cursor, "canvasHeight");
          final int _cursorIndexOfFrameOnTop = CursorUtil.getColumnIndexOrThrow(_cursor, "frameOnTop");
          final List<PhotoTemplateEntity> _result = new ArrayList<PhotoTemplateEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PhotoTemplateEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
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
            _item = new PhotoTemplateEntity(_tmpId,_tmpName,_tmpCaptureCount,_tmpCountdownSeconds,_tmpLayoutJson,_tmpFrameOverlayJson,_tmpBackgroundUri,_tmpCanvasWidth,_tmpCanvasHeight,_tmpFrameOnTop);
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
      final Continuation<? super PhotoTemplateEntity> $completion) {
    final String _sql = "SELECT * FROM photo_templates WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<PhotoTemplateEntity>() {
      @Override
      @Nullable
      public PhotoTemplateEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfCaptureCount = CursorUtil.getColumnIndexOrThrow(_cursor, "captureCount");
          final int _cursorIndexOfCountdownSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "countdownSeconds");
          final int _cursorIndexOfLayoutJson = CursorUtil.getColumnIndexOrThrow(_cursor, "layoutJson");
          final int _cursorIndexOfFrameOverlayJson = CursorUtil.getColumnIndexOrThrow(_cursor, "frameOverlayJson");
          final int _cursorIndexOfBackgroundUri = CursorUtil.getColumnIndexOrThrow(_cursor, "backgroundUri");
          final int _cursorIndexOfCanvasWidth = CursorUtil.getColumnIndexOrThrow(_cursor, "canvasWidth");
          final int _cursorIndexOfCanvasHeight = CursorUtil.getColumnIndexOrThrow(_cursor, "canvasHeight");
          final int _cursorIndexOfFrameOnTop = CursorUtil.getColumnIndexOrThrow(_cursor, "frameOnTop");
          final PhotoTemplateEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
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
            _result = new PhotoTemplateEntity(_tmpId,_tmpName,_tmpCaptureCount,_tmpCountdownSeconds,_tmpLayoutJson,_tmpFrameOverlayJson,_tmpBackgroundUri,_tmpCanvasWidth,_tmpCanvasHeight,_tmpFrameOnTop);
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
