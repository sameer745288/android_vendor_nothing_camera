/*
 * SPDX-FileCopyrightText: 2026 sameer745288
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.sam.glyphengine.camera;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.hardware.lights.ColorSequence;
import android.hardware.lights.Light;
import android.hardware.lights.LightState;
import android.hardware.lights.LightsManager;
import android.hardware.lights.LightsRequest;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.util.Log;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stands in for the system LightsManager in Nothing Camera's LedController. Stock has a lights HAL
 * with the camera's Glyph light. Here GlyphEngine owns the LEDs, so its CameraLightService gets
 * the requests. Without that service the lights stay off and the camera works as usual.
 */
public final class CameraGlyphLights extends LightsManager implements ServiceConnection {
    private static final String TAG = "CameraGlyphLights";
    private static final int CAMERA_LIGHT = 106;

    private static final String ENGINE = "dev.sam.glyphengine";
    // ICameraLights.aidl of GlyphEngine
    private static final String DESCRIPTOR = ENGINE + ".ICameraLights";
    private static final int REQUEST = IBinder.FIRST_CALL_TRANSACTION;
    private static final int CLOSE = IBinder.FIRST_CALL_TRANSACTION + 1;

    private final Context mContext;
    /** The last request of every open session that made one. */
    private final Map<IBinder, int[]> mRequests = new LinkedHashMap<>();
    private boolean mBound;
    private IBinder mEngine;

    public CameraGlyphLights(Context context) {
        Context app = context.getApplicationContext();
        mContext = app != null ? app : context;
    }

    @Override
    public List<Light> getLights() {
        return Collections.singletonList(
                new Light.Builder(CAMERA_LIGHT, 0, Light.LIGHT_TYPE_CAMERA).build());
    }

    @Override
    public LightState getLightState(Light light) {
        return new LightState.Builder().build();
    }

    @Override
    public ColorSequence getLightSequence(Light light) {
        return null;
    }

    @Override
    public LightsSession openSession() {
        return new Session(this);
    }

    @Override
    public LightsSession openSession(int priority) {
        return new Session(this);
    }

    private static final class Session extends LightsSession {
        private final CameraGlyphLights mLights;

        Session(CameraGlyphLights lights) {
            mLights = lights;
        }

        @Override
        public void requestLights(LightsRequest request) {
            List<Integer> ids = request.getLights();
            List<LightState> states = request.getLightStates();
            for (int i = 0; i < ids.size(); i++) {
                mLights.request(getToken(), ids.get(i), states.get(i).getColor());
            }
        }

        @Override
        public void close() {
            mLights.close(getToken());
        }
    }

    private synchronized void request(IBinder session, int light, int code) {
        int[] request = {light, code};
        mRequests.remove(session);
        mRequests.put(session, request);
        if (mEngine != null) {
            send(REQUEST, session, request);
        } else if (!mBound) {
            bind();
        }
    }

    private synchronized void close(IBinder session) {
        if (mRequests.remove(session) == null) return;
        if (mEngine != null) send(CLOSE, session, null);
        if (mRequests.isEmpty()) unbind();
    }

    private void bind() {
        Intent service = new Intent().setClassName(ENGINE, ENGINE + ".CameraLightService");
        mBound = true;
        try {
            if (mContext.bindService(service, this, Context.BIND_AUTO_CREATE)) return;
        } catch (SecurityException e) {
            Log.w(TAG, "Cannot use the Glyph lights", e);
        }
        unbind();
    }

    private void unbind() {
        if (!mBound) return;
        mBound = false;
        mEngine = null;
        // Also needed after a failed bind.
        mContext.unbindService(this);
    }

    private void send(int code, IBinder session, int[] request) {
        Parcel data = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR);
            data.writeStrongBinder(session);
            if (request != null) {
                data.writeInt(request[0]);
                data.writeInt(request[1]);
            }
            mEngine.transact(code, data, null, IBinder.FLAG_ONEWAY);
        } catch (RemoteException e) {
            Log.w(TAG, "GlyphEngine is gone", e);
        } finally {
            data.recycle();
        }
    }

    @Override
    public synchronized void onServiceConnected(ComponentName name, IBinder engine) {
        if (!mBound) return;
        mEngine = engine;
        for (Map.Entry<IBinder, int[]> entry : mRequests.entrySet()) {
            send(REQUEST, entry.getKey(), entry.getValue());
        }
    }

    /** Android connects again by itself. */
    @Override
    public synchronized void onServiceDisconnected(ComponentName name) {
        mEngine = null;
    }

    /** The next request binds again. */
    @Override
    public synchronized void onBindingDied(ComponentName name) {
        unbind();
    }

    @Override
    public synchronized void onNullBinding(ComponentName name) {
        unbind();
    }
}
