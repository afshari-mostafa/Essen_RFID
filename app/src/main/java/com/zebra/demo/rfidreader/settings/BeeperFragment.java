package com.zebra.demo.rfidreader.settings;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.zebra.demo.ActiveDeviceActivity;
import com.zebra.rfid.api3.BEEPER_VOLUME;
import com.zebra.rfid.api3.InvalidUsageException;
import com.zebra.rfid.api3.OperationFailureException;
import com.zebra.demo.R;
import com.zebra.demo.rfidreader.common.Constants;
import com.zebra.demo.rfidreader.common.CustomProgressDialog;
import com.zebra.demo.rfidreader.rfid.RFIDController;
import com.zebra.rfid.api3.RFIDResults;
import static com.zebra.rfid.api3.GenericUtil.isCharmanderDevice;



import static com.zebra.demo.scanner.helpers.ActiveDeviceAdapter.MAIN_RFID_SETTINGS_TAB;

/**
 * A simple {@link android.support.v4.app.Fragment} subclass.
 * <p/>
 * Use the {@link BeeperFragment#newInstance} factory method to
 * create an instance of this fragment.
 * <p/>
 * Fragment to show the UI for Beeper settings.
 */
public class BeeperFragment extends BackPressedFragment {
    private CheckBox sledBeeper;
    private CheckBox hostBeeper;
    private Spinner volumeSpinner;
    private TextView Volume;
    private TextView SledBeepertext;
    private ArrayAdapter<CharSequence> volumeAdapter;
    private static final String TAG = "BeeperFragment";
    RFIDResults result;

    public BeeperFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @return A new instance of fragment BeeperFragment.
     */

    private void applyHostBeepVolumeFromUI() {
        int volIdx = volumeSpinner.getSelectedItemPosition(); // 0..3
        int pct = (volIdx==0?100 : volIdx==1?75 : volIdx==2?50 : 0);

        // cache for UI only (no effect on MC33 hardware beeper)
        RFIDController.beeperVolume = (volIdx==3) ? BEEPER_VOLUME.QUIET_BEEP : BEEPER_VOLUME.HIGH_BEEP;
        RFIDController.hostBeeperEnabled = hostBeeper.isChecked();
        RFIDController.hostBeeperVolIdx  = volumeSpinner.getSelectedItemPosition();

        // Release any previous generator to avoid leaks
        if (RFIDController.toneGenerator != null) {
            try { RFIDController.toneGenerator.release(); } catch (Exception ignored) {}
            RFIDController.toneGenerator = null;
        }
        // Create new TG (or none if QUIET)
        if (RFIDController.hostBeeperEnabled && volIdx != 3) {
            RFIDController.toneGenerator = new ToneGenerator(AudioManager.STREAM_DTMF, pct);
        }
    }


    public static BeeperFragment newInstance() {
        return new BeeperFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_beeper, container, false);
    }

    @Override
    public void onAttach(Activity activity) {
        super.onAttach(activity);
    }

    @Override
    public void onDetach() {
        super.onDetach();
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        sledBeeper = (CheckBox) getActivity().findViewById(R.id.sledBeeper);
        hostBeeper = (CheckBox) getActivity().findViewById(R.id.hostBeeper);
        volumeSpinner = (Spinner) getActivity().findViewById(R.id.volumeSpinner);
        SledBeepertext =  (TextView) getActivity().findViewById(R.id.SledBeepertext);
        Volume = (TextView) getActivity().findViewById(R.id.Volume);
        if (RFIDController.mConnectedReader != null) {
            //if (!RFIDController.mConnectedReader.getHostName().startsWith("RFD8500")) {
            if (RFIDController.mConnectedReader.getHostName().startsWith("MC33")) {
                sledBeeper.setChecked(false);
                sledBeeper.setEnabled(false);
                hostBeeper.setEnabled(true);
            }else if (RFIDController.mConnectedReader.getHostName().startsWith("RFD40") || RFIDController.mConnectedReader.getHostName().startsWith("RFD90")) {
                sledBeeper.setEnabled(true);
                sledBeeper.setChecked(true);
                hostBeeper.setChecked(false);
            } else if ("RE40".equalsIgnoreCase(model) || isCharmanderDevice()){
                sledBeeper.setChecked(false);
                sledBeeper.setEnabled(false);
                volumeSpinner.setEnabled(false);
                Volume.setTextColor(Color.LTGRAY);
                SledBeepertext.setTextColor(Color.LTGRAY);
            }
        }


        hostBeeper.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!("RE40".equalsIgnoreCase(model) || isCharmanderDevice())){
                    if (((CheckBox) view).isChecked() || sledBeeper.isChecked()) {
                        ((Spinner) volumeSpinner).getSelectedView().setEnabled(true);
                        volumeSpinner.setEnabled(true);
                    } else if (!sledBeeper.isChecked()) {
                        //   volumeSpinner.setVisibility(View.INVISIBLE);
                        ((Spinner) volumeSpinner).getSelectedView().setEnabled(false);
                        volumeSpinner.setEnabled(false);
                    }
                }
            }
        });
        sledBeeper.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (((CheckBox) view).isChecked() || hostBeeper.isChecked()) {
                    ((Spinner) volumeSpinner).getSelectedView().setEnabled(true);
                    volumeSpinner.setEnabled(true);
                } else if (!hostBeeper.isChecked()) {
                    //   volumeSpinner.setVisibility(View.INVISIBLE);
                    ((Spinner) volumeSpinner).getSelectedView().setEnabled(false);
                    volumeSpinner.setEnabled(false);
                }
            }
        });
        volumeAdapter = ArrayAdapter.createFromResource(getActivity(), R.array.beeper_volume_array, R.layout.custom_spinner_layout);
        volumeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        volumeSpinner.setAdapter(volumeAdapter);
        if (RFIDController.beeperVolume != null && !("RE40".equalsIgnoreCase(model) || isCharmanderDevice())) {
            if (RFIDController.beeperVolume.equals(BEEPER_VOLUME.QUIET_BEEP)) {
                    hostBeeper.setChecked(false);
                    volumeSpinner.setEnabled(false);
                if (RFIDController.beeperspinner_status != 3)
                    volumeSpinner.setSelection(RFIDController.beeperspinner_status);

            } else if (!RFIDController.beeperVolume.equals(BEEPER_VOLUME.QUIET_BEEP)) {
                hostBeeper.setChecked(true);
                if (RFIDController.mConnectedReader != null) {
                    if (RFIDController.mConnectedReader.getHostName().startsWith("MC33")) {
                        volumeSpinner.setSelection(RFIDController.beeperVolume.getValue());
                        volumeSpinner.setEnabled(true);
                        sledBeeper.setChecked(false);
                        sledBeeper.setEnabled(false);

                    }else if (RFIDController.mConnectedReader.getHostName().startsWith("RFD40") || RFIDController.mConnectedReader.getHostName().startsWith("RFD90")) {
                        volumeSpinner.setSelection(RFIDController.beeperVolume.getValue());
                        volumeSpinner.setEnabled(true);
                        //hostBeeper.setChecked(false);
                        //hostBeeper.setEnabled(false);
                        //hostBeeper.setVisibility(View.INVISIBLE);

                    }
                }
            }
        }
        //setting Beeper for RE40 devices and Charmander device
        if (RFIDController.mConnectedReader != null && ("RE40".equalsIgnoreCase(model) || isCharmanderDevice())){
            BEEPER_VOLUME beeper_volume_host = null;
            try {
                beeper_volume_host = RFIDController.mConnectedReader.Config.getBeeperVolume();
                RFIDController.hostBeeperVolume = beeper_volume_host;
            } catch (InvalidUsageException e) {
                if( e!= null && e.getStackTrace().length>0){ Log.e(TAG, e.getStackTrace()[0].toString()); }
            } catch (OperationFailureException e) {
                beeper_volume_host = RFIDController.hostBeeperVolume;
                if( e!= null && e.getStackTrace().length>0){ Log.e(TAG, e.getStackTrace()[0].toString()); }
            }
            if (beeper_volume_host != null) {
                if (beeper_volume_host.equals(BEEPER_VOLUME.HIGH_BEEP))
                    hostBeeper.setChecked(true);
                else
                    hostBeeper.setChecked(false);
            }
        }


        if (RFIDController.mConnectedReader != null && !("RE40".equalsIgnoreCase(model) || isCharmanderDevice())) {
            BEEPER_VOLUME beeper_volume = null;
            try {
                beeper_volume = RFIDController.mConnectedReader.Config.getBeeperVolume();
                RFIDController.sledBeeperVolume = beeper_volume;

            } catch (InvalidUsageException e) {
                if( e!= null && e.getStackTrace().length>0){ Log.e(TAG, e.getStackTrace()[0].toString()); }
            } catch (OperationFailureException e) {

                beeper_volume = RFIDController.sledBeeperVolume;
                if( e!= null && e.getStackTrace().length>0){ Log.e(TAG, e.getStackTrace()[0].toString()); }
            }
            if (beeper_volume != null) {
                if (beeper_volume.equals(BEEPER_VOLUME.QUIET_BEEP)) {
                    sledBeeper.setChecked(false);
                    if (!RFIDController.beeperVolume.equals(BEEPER_VOLUME.QUIET_BEEP)) {
                        hostBeeper.setChecked(true);
                        volumeSpinner.setSelection(RFIDController.beeperVolume.getValue());
                        volumeSpinner.setEnabled(true);
                    } else {
                        volumeSpinner.setEnabled(false);
                        if (RFIDController.beeperspinner_status != 3)
                            volumeSpinner.setSelection(RFIDController.beeperspinner_status);
                    }
                } else if (!beeper_volume.equals(BEEPER_VOLUME.QUIET_BEEP)) {
                    sledBeeper.setChecked(true);
                    if (RFIDController.beeperVolume.equals(BEEPER_VOLUME.QUIET_BEEP)) {
                        volumeSpinner.setSelection(beeper_volume.getValue());
                        volumeSpinner.setEnabled(true);
                    } else {
                        volumeSpinner.setSelection(RFIDController.beeperVolume.getValue());
                        volumeSpinner.setEnabled(true);
                    }
                }
            }
        }
    }

    String modelName = RFIDController.mConnectedDevice.getName();
    String model = RFIDController.mConnectedDevice.getDeviceCapability(modelName);

    //setting Beeper for RE40 devices and Charmander device
    private void setBeeperEnable(boolean bhostBeeper) {
        boolean bResult = false;
        if(!RFIDController.mIsInventoryRunning && !RFIDController.isLocatingTag){
            try {
                if (bhostBeeper) {
                    if (RFIDController.mConnectedReader != null) {
                        RFIDController.mConnectedReader.Config.setBeeperVolume(BEEPER_VOLUME.HIGH_BEEP);  // Code to enable the beeper
                        RFIDController.hostBeeperVolume = BEEPER_VOLUME.HIGH_BEEP;
                        bResult = true;
                    }
                } else {
                    if (RFIDController.mConnectedReader != null) {
                        RFIDController.mConnectedReader.Config.setBeeperVolume(BEEPER_VOLUME.QUIET_BEEP); // Code to disable the beeper
                        RFIDController.hostBeeperVolume = BEEPER_VOLUME.QUIET_BEEP;
                        bResult = true;
                    }
                }
            } catch (InvalidUsageException e) {
                if( e!= null && e.getStackTrace().length>0){ Log.e(TAG, e.getStackTrace()[0].toString()); }
                bResult = false ;
            } catch (OperationFailureException e) {
                if( e!= null && e.getStackTrace().length>0){ Log.e(TAG, e.getStackTrace()[0].toString()); }
                bResult = false ;
            }
            if(bResult){
                Toast.makeText(getActivity(), R.string.status_success_message, Toast.LENGTH_SHORT).show();
            }else{
                Toast.makeText(getActivity(), R.string.status_failure_message, Toast.LENGTH_SHORT).show();
            }
        }else{
            Toast.makeText(getActivity(), getString(R.string.status_failure_message)+ "\n" + "Operation In Progress", Toast.LENGTH_SHORT).show();
        }
    }

    public void onBackPressed() {
        if (RFIDController.mConnectedReader != null && !("RE40".equalsIgnoreCase(model) || isCharmanderDevice())) {
            if ((hostBeeper.isChecked() && RFIDController.beeperVolume != null && RFIDController.beeperVolume.getValue() != volumeSpinner.getSelectedItemPosition()) || (sledBeeper.isEnabled() && sledBeeper.isChecked() && RFIDController.sledBeeperVolume != null && RFIDController.sledBeeperVolume.getValue() != volumeSpinner.getSelectedItemPosition())) {
                new Task_SetVolume(volumeSpinner.getSelectedItemPosition()).execute();
            } else if ((RFIDController.mConnectedReader.getHostName().startsWith("RFD40") || RFIDController.mConnectedReader.getHostName().startsWith("RFD90") || RFIDController.mConnectedReader.getHostName().startsWith("RFD8500"))
                    && (hostBeeper.isChecked() && RFIDController.beeperVolume.getValue() == volumeSpinner.getSelectedItemPosition()
                    && !sledBeeper.isChecked()) || (sledBeeper.isChecked() && RFIDController.sledBeeperVolume.getValue() == volumeSpinner.getSelectedItemPosition()
                    && !hostBeeper.isChecked())) {
                if (RFIDController.beeperVolume.getValue() != volumeSpinner.getSelectedItemPosition()) {
                    if(getActivity() instanceof SettingsDetailActivity)
                        ((SettingsDetailActivity) getActivity()).callBackPressed();
                    else if(getActivity() instanceof ActiveDeviceActivity) {
                        ((ActiveDeviceActivity) getActivity()).callBackPressed();
                        ((ActiveDeviceActivity) getActivity()).loadNextFragment(MAIN_RFID_SETTINGS_TAB);
                    }
                } else if (RFIDController.sledBeeperVolume.getValue() != volumeSpinner.getSelectedItemPosition()) {
                    if(getActivity() instanceof SettingsDetailActivity)
                        ((SettingsDetailActivity) getActivity()).callBackPressed();
                    else if(getActivity() instanceof ActiveDeviceActivity) {
                        ((ActiveDeviceActivity) getActivity()).callBackPressed();
                        ((ActiveDeviceActivity) getActivity()).loadNextFragment(MAIN_RFID_SETTINGS_TAB);
                    }
                } else {
                    new Task_SetVolume(volumeSpinner.getSelectedItemPosition()).execute();
                }
            } else if ((!hostBeeper.isChecked() && RFIDController.beeperVolume != null && !RFIDController.beeperVolume.equals(BEEPER_VOLUME.QUIET_BEEP)) || (sledBeeper.isEnabled() && !sledBeeper.isChecked() && RFIDController.sledBeeperVolume != null && !RFIDController.sledBeeperVolume.equals(BEEPER_VOLUME.QUIET_BEEP))) {
                RFIDController.beeperspinner_status = volumeSpinner.getSelectedItemPosition();
                new Task_SetVolume(Constants.QUIET_BEEPER).execute();


            } else {
                if(getActivity() instanceof SettingsDetailActivity)
                    ((SettingsDetailActivity) getActivity()).callBackPressed();
                if(getActivity() instanceof ActiveDeviceActivity) {
                    ((ActiveDeviceActivity) getActivity()).callBackPressed();
                    ((ActiveDeviceActivity) getActivity()).loadNextFragment(MAIN_RFID_SETTINGS_TAB);
                }

            }
        } else {
            boolean bhostBeeper = false;
            bhostBeeper = hostBeeper.isChecked();
            if((hostBeeper.isChecked() && RFIDController.hostBeeperVolume== BEEPER_VOLUME.HIGH_BEEP)){
                // No change in setting
            }else if((hostBeeper.isChecked() == false && RFIDController.hostBeeperVolume==BEEPER_VOLUME.QUIET_BEEP)){
                // No change in setting
            }else{
                setBeeperEnable(bhostBeeper);
            }

            if(getActivity() instanceof SettingsDetailActivity)
                ((SettingsDetailActivity) getActivity()).callBackPressed();
            if(getActivity() instanceof ActiveDeviceActivity) {
                ((ActiveDeviceActivity) getActivity()).callBackPressed();
                ((ActiveDeviceActivity) getActivity()).loadNextFragment(MAIN_RFID_SETTINGS_TAB);
            }
        }
    }

    /**
     * method to update battery screen when device got disconnected
     */
    public void deviceDisconnected() {
        hostBeeper.setChecked(false);
    }

    private class Task_SetVolume extends AsyncTask<Void, Void, Boolean> {
        private final int volume;
        private OperationFailureException operationFailureException;
        private InvalidUsageException invalidUsageException;
        private ProgressDialog progressDialog;
        private int percantageVolume = 100;
        private boolean bsledBeeper = false;
        private boolean bhostBeeper = false;
        private boolean bsledBeeperEnable = false;

        public Task_SetVolume(int volume) {
            this.volume = volume;
        }

        @Override
        protected void onPreExecute() {
            bsledBeeper = sledBeeper.isChecked();
            bhostBeeper = hostBeeper.isChecked();
            bsledBeeperEnable = sledBeeper.isEnabled();
            progressDialog = new CustomProgressDialog(getActivity(), getString(R.string.beeper_volume_title));
            progressDialog.show();
        }

        @Override
        protected Boolean doInBackground(Void... params) {
            Boolean bResult = true;
            try {
                if (RFIDController.mConnectedReader != null) {
                    final String host = RFIDController.mConnectedReader.getHostName();
                    final boolean isMC33 = (host != null && host.startsWith("MC33"));

                    // Old: only run when bsledBeeperEnable == true
                    // New: if MC33 OR sled is enabled, push the volume to the reader
                    if (isMC33 || bsledBeeperEnable) {
                        BEEPER_VOLUME target;
                        switch (volume) { // spinner positions 0..3 must map to HIGH..QUIET
                            case 0:  target = BEEPER_VOLUME.HIGH_BEEP; break;
                            case 1:  target = BEEPER_VOLUME.MEDIUM_BEEP; break;
                            case 2:  target = BEEPER_VOLUME.LOW_BEEP; break;
                            case 3:  target = BEEPER_VOLUME.QUIET_BEEP; break;
                            default: target = BEEPER_VOLUME.QUIET_BEEP; break;
                        }
                        RFIDController.mConnectedReader.Config.setBeeperVolume(target);
                        // keep both caches in sync
                        RFIDController.sledBeeperVolume  = target;
                        RFIDController.beeperVolume      = target;
                    } else {
                        // (Non-MC33 case where sled is disabled): explicitly quiet the reader
                        RFIDController.mConnectedReader.Config.setBeeperVolume(BEEPER_VOLUME.QUIET_BEEP);
                        RFIDController.sledBeeperVolume  = BEEPER_VOLUME.QUIET_BEEP;
                    }

                    SharedPreferences sp = getActivity()
                            .getSharedPreferences(getString(R.string.pref_beeper), Context.MODE_PRIVATE);
                    sp.edit()
                            .putBoolean(getString(R.string.pref_host_beeper_enabled), hostBeeper.isChecked())
                            .putInt(getString(R.string.beeper_volume), volumeSpinner.getSelectedItemPosition())
                            .apply();


                    // Set preview tone loudness (host tone), optional
                    percantageVolume = (volume==0?100:volume==1?75:volume==2?50:0);
                }
            } catch (InvalidUsageException e) {
                invalidUsageException = e; bResult = false;
            } catch (OperationFailureException e) {
                operationFailureException = e; bResult = false;
            }
            return bResult;
        }


        @Override
        protected void onPostExecute(Boolean ok) {
            progressDialog.cancel();
            // ... existing error toasts ...

            // MC33: host beep only
            if (RFIDController.mConnectedReader != null &&
                    RFIDController.mConnectedReader.getHostName() != null &&
                    RFIDController.mConnectedReader.getHostName().startsWith("MC33")) {
                applyHostBeepVolumeFromUI();
            }


            if (ok && RFIDController.mConnectedReader != null) {
                try {
                    BEEPER_VOLUME current = RFIDController.mConnectedReader.Config.getBeeperVolume();
                    RFIDController.sledBeeperVolume = current;
                    RFIDController.beeperVolume = current;
                    volumeSpinner.setSelection(current.getValue()); // assumes enum values 0..3
                    hostBeeper.setChecked(current != BEEPER_VOLUME.QUIET_BEEP);
                    // MC33: sled remains disabled but reflects actual state
                } catch (Exception ignored) {}
                Toast.makeText(getActivity(), R.string.status_success_message, Toast.LENGTH_SHORT).show();
            }

            // navigate back as you do now
            super.onPostExecute(ok);
            if (getActivity() instanceof SettingsDetailActivity)
                ((SettingsDetailActivity) getActivity()).callBackPressed();
            if (getActivity() instanceof ActiveDeviceActivity) {
                ((ActiveDeviceActivity) getActivity()).loadNextFragment(MAIN_RFID_SETTINGS_TAB);
            }
        }

    }

}
