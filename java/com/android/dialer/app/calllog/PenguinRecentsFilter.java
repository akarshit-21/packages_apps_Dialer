package com.android.dialer.app.calllog;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;

import com.android.dialer.callrecord.CallRecording;
import com.android.dialer.callrecord.CallRecordingDataStore;
import com.android.dialer.callrecord.CallRecordingNumbers;
import com.android.dialer.common.LogUtil;
import com.android.dialer.phonenumbercache.CallLogQuery;
import com.android.dialer.universaldialer.UniversalDialer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Additional filters for the Penguin main Recents pager, applied before call grouping. */
final class PenguinRecentsFilter {
  static final int VOIP = -2;
  static final int RECORDED = -3;
  static final int SIM_1 = -4;
  static final int SIM_2 = -5;

  private PenguinRecentsFilter() {}

  static boolean isExtra(int type) {
    return type == VOIP || type == RECORDED || type == SIM_1 || type == SIM_2;
  }

  /** Runs off the UI thread. The caller owns both cursors. */
  static Cursor filter(Context context, Cursor source, int type) {
    MatrixCursor result = new MatrixCursor(source.getColumnNames());
    try {
      Map<String, Integer> slots = type == SIM_1 || type == SIM_2
          ? activeSimSlots(context) : new HashMap<>();
      Map<Long, Set<String>> recordings = type == RECORDED
          ? recordedCalls(context) : new HashMap<>();
      String fallbackCountry = type == RECORDED ? CallRecordingNumbers.countryIso(context) : "";
      source.moveToPosition(-1);
      while (source.moveToNext()) {
        String component = source.getString(CallLogQuery.ACCOUNT_COMPONENT_NAME);
        String account = source.getString(CallLogQuery.ACCOUNT_ID);
        boolean matches = false;
        if (type == VOIP) {
          matches = UniversalDialer.isVoipAccount(component);
        } else if (type == RECORDED) {
          Set<String> numbers = recordings.get(source.getLong(CallLogQuery.DATE));
          String country = source.getString(CallLogQuery.COUNTRY_ISO);
          String key = CallRecordingNumbers.key(source.getString(CallLogQuery.NUMBER),
              country == null || country.isEmpty() ? fallbackCountry : country);
          matches = numbers != null && !key.isEmpty() && numbers.contains(key);
        } else {
          Integer slot = slots.get(accountKey(component, account));
          matches = slot != null && slot == (type == SIM_1 ? 0 : 1);
        }
        if (matches) {
          MatrixCursor.RowBuilder row = result.newRow();
          for (int column = 0; column < source.getColumnCount(); column++) {
            switch (source.getType(column)) {
              case Cursor.FIELD_TYPE_NULL: row.add(null); break;
              case Cursor.FIELD_TYPE_INTEGER: row.add(source.getLong(column)); break;
              case Cursor.FIELD_TYPE_FLOAT: row.add(source.getDouble(column)); break;
              case Cursor.FIELD_TYPE_BLOB: row.add(source.getBlob(column)); break;
              default: row.add(source.getString(column)); break;
            }
          }
        }
      }
      return result;
    } catch (RuntimeException e) {
      result.close();
      LogUtil.w("PenguinRecentsFilter.filter", "Could not filter calls: " + e);
      return new MatrixCursor(source.getColumnNames());
    }
  }

  private static String accountKey(String component, String id) {
    return component + "\n" + id;
  }

  /** Only confirmed active SIM slots are matched; do not infer slots from account order. */
  private static Map<String, Integer> activeSimSlots(Context context) {
    Map<String, Integer> slots = new HashMap<>();
    TelecomManager telecom = context.getSystemService(TelecomManager.class);
    TelephonyManager telephony = context.getSystemService(TelephonyManager.class);
    SubscriptionManager subscriptions = context.getSystemService(SubscriptionManager.class);
    if (telecom == null || telephony == null || subscriptions == null) {
      return slots;
    }
    try {
      for (PhoneAccountHandle handle : telecom.getCallCapablePhoneAccounts()) {
        TelephonyManager perAccount = telephony.createForPhoneAccountHandle(handle);
        if (perAccount == null) {
          continue;
        }
        SubscriptionInfo subscription =
            subscriptions.getActiveSubscriptionInfo(perAccount.getSubscriptionId());
        if (subscription != null && subscription.getSimSlotIndex() >= 0) {
          slots.put(accountKey(handle.getComponentName().flattenToString(), handle.getId()),
              subscription.getSimSlotIndex());
        }
      }
    } catch (RuntimeException e) {
      LogUtil.w("PenguinRecentsFilter.activeSimSlots", "SIM slots unavailable: " + e);
    }
    return slots;
  }

  private static Map<Long, Set<String>> recordedCalls(Context context) {
    Map<Long, Set<String>> recorded = new HashMap<>();
    CallRecordingDataStore store = new CallRecordingDataStore();
    try {
      store.open(context);
      String country = CallRecordingNumbers.countryIso(context);
      for (CallRecording recording : store.getAllRecordings()) {
        String key = CallRecordingNumbers.key(recording.phoneNumber, country);
        if (!key.isEmpty()) {
          recorded.computeIfAbsent(recording.creationTime, date -> new HashSet<>()).add(key);
        }
      }
    } finally {
      store.close();
    }
    return recorded;
  }
}
