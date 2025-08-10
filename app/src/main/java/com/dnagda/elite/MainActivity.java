package com.dnagda.elite;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.provider.Settings;
import android.os.Build;
import android.os.Bundle;
import android.transition.TransitionManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;
import rikka.shizuku.Shizuku;

import java.io.File;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    //Options variables
    TextView FPSPercentage;
    TextView tweakedResolution;
    SeekBar resolutionSeekBar;
    float[] coefficients = new float[2]; //Width, Height
    private static final int REQUEST_CODE_SHIZUKU = 1000;
    private final rikka.shizuku.Shizuku.OnRequestPermissionResultListener shizukuPermissionResultListener = new rikka.shizuku.Shizuku.OnRequestPermissionResultListener() {
        @Override
        public void onRequestPermissionResult(int requestCode, int grantResult) {
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    settingsManager.setRootState(true);
                } else {
                    finish();
                }
                rikka.shizuku.Shizuku.removeRequestPermissionResultListener(this);
            }
        }
    };

    ProgressBar circularProgressBar;
    int lastProgress = 0; //This is used to set the progress before API 24
    ImageButton settingsSwitch;

    SettingsManager settingsManager;
    Boolean settingsShown = false;
    CheckBox[] optionCheckboxes = new CheckBox[3];

    ConstraintSet layoutSettingsHidden = new ConstraintSet();
    ConstraintSet layoutSettingShown = new ConstraintSet();

    //Dialog gameListPopUp;
    List<GameApp> gameList;

    //Recently added games
    GameApp[] recentGameApp = new GameApp[6];
    TextView[] recentGameAppTitle = new TextView[6];
    ImageButton[] recentGameAppLogo = new ImageButton[6];

    @SuppressLint("DefaultLocale")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);
        // Do not touch Shizuku APIs here; we will prompt the user instead

        settingsManager = new SettingsManager(this);

        //Compute coefficient
        coefficients[0] = computeCoefficients(true);
        coefficients[1] = computeCoefficients(false);

        //The file created when DPI is changed
        File tmpFile = new File(this.getApplicationInfo().dataDir + "/tmp");
        if (tmpFile.exists()){
            tmpFile.delete();
        }else {
            if (settingsManager.getOriginalWidth() != settingsManager.getCurrentWidth()) {
                showResetPopup();
            }
        }

        //Mostly linking stuff to the view
        FPSPercentage = findViewById(R.id.textViewPercentage);
        FPSPercentage.setText(String.format("+%d%%", (int) (settingsManager.getLastResolutionScale() * 0.8)));

        TextView nativeResolution = findViewById(R.id.textViewNativeResolution);
        nativeResolution.setText(String.format("%s\n%dx%d%s", getString(R.string.resolution), settingsManager.getOriginalHeight(), settingsManager.getOriginalWidth(), getString(R.string.progressive)));
        tweakedResolution = findViewById(R.id.textViewTweakedResolution);
        tweakedResolution.setText(String.format("%s\n%dx%d%s", getString(R.string.resolution_tweaked),(int) ((coefficients[1] * settingsManager.getLastResolutionScale()) + settingsManager.getOriginalHeight()), (int) ((coefficients[0] * settingsManager.getLastResolutionScale()) + settingsManager.getOriginalWidth()) , getString(R.string.progressive)));

        resolutionSeekBar = findViewById(R.id.seekBarRes);
        resolutionSeekBar.setProgress(settingsManager.getLastResolutionScale());

        circularProgressBar = findViewById(R.id.progressBar);
        circularProgressBar.setProgress(resolutionSeekBar.getProgress());
        lastProgress = resolutionSeekBar.getProgress();

        ImageButton addGame = findViewById(R.id.addGameButton);

        init();

        // Shizuku: set up listeners and prompt for setup/permission
        rikka.shizuku.Shizuku.addBinderReceivedListener(new rikka.shizuku.Shizuku.OnBinderReceivedListener() {
            @Override
            public void onBinderReceived() {
                requestShizukuPermission();
            }
        });
        rikka.shizuku.Shizuku.addBinderDeadListener(new rikka.shizuku.Shizuku.OnBinderDeadListener() {
            @Override
            public void onBinderDead() {
                showShizukuDisconnectedDialog();
            }
        });
        checkAndSetupShizuku(this);

        if (settingsManager.isFirstLaunch()){
            showDisclaimerPopup();
        }

        //Options
        initializeOptions();

        //Add the click listener for all of them;
        setOptionsOnClickListener();

        //Make them uncheckable since there are hidden
        setOptionsClickable(false);

        //Recent GameApps
        initializeRecentGames();

        layoutSettingsHidden.clone((ConstraintLayout) findViewById(R.id.MainActivity));
        layoutSettingShown.clone(this, R.layout.activity_main_options_shown);

        settingsSwitch = findViewById(R.id.imageButtonSettingSwitch);
        settingsSwitch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                TransitionManager.beginDelayedTransition((ConstraintLayout) findViewById(R.id.MainActivity));
                ConstraintSet constrain;
                if(settingsShown){
                    constrain = layoutSettingsHidden;
                    setRecentGameAppClickable(true);
                    setOptionsClickable(false);
                }else{
                    constrain = layoutSettingShown;
                    setRecentGameAppClickable(false);
                    setOptionsClickable(true);
                }

                constrain.applyTo((ConstraintLayout) findViewById(R.id.MainActivity));
                settingsShown = !settingsShown;

            }
        });

        resolutionSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int i, boolean b) {
                circularProgressBar.incrementProgressBy((i- lastProgress));
                lastProgress = i;
                FPSPercentage.setText(String.format("+%d%%", (int) (i * 0.8)));

                tweakedResolution.setText(String.format("%s\n%dx%d%s", getString(R.string.resolution_tweaked),(int) (Math.ceil(coefficients[1] * i) + settingsManager.getOriginalHeight()), (int) (Math.ceil(coefficients[0] * i) + settingsManager.getOriginalWidth()), getString(R.string.progressive)));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        addGame.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showAddGame(true, settingsManager.findFirstEmptyRecentGameApp());
            }
        });

    }

    void init() {
        // Skip Shizuku state logging to avoid early binder access

        Log.d("DEVICE RAM","IS LOW ?");

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ) {
            int canQueryPackages = ContextCompat.checkSelfPermission(this, Manifest.permission.QUERY_ALL_PACKAGES);
            Log.d("QUERY PACKAGES", String.valueOf(canQueryPackages));
            if(canQueryPackages == -1 /*Permission denied*/ ){
                Toast.makeText(this,"No permission",Toast.LENGTH_LONG).show();
            }
        }

        return;
    }

    void showGameListPopup(Context context, boolean onlyAddGames, final int gameAppIndex){
        final Dialog gameListPopUp = new Dialog(this);

        int xScreen = context.getResources().getDisplayMetrics().widthPixels;
        int yScreen = context.getResources().getDisplayMetrics().heightPixels;

        gameListPopUp.setContentView(R.layout.add_game_layout);
        gameListPopUp.getWindow().setLayout((int) Math.ceil(xScreen*0.90),(int) Math.min(Math.ceil(yScreen*0.85),gameList.size()*200 + (onlyAddGames ? 200 : 0)) );//The magic number 200 correspond to one GameApp item + one space

        LinearLayout layout = (LinearLayout) gameListPopUp.findViewById(R.id.gameListLayout);
        LayoutInflater inflater = (LayoutInflater) this.getSystemService(LAYOUT_INFLATER_SERVICE);

        for(int i = 0; i < gameList.size(); i++ ){

            View child = inflater.inflate(R.layout.game_app_item, null);
            TextView title = child.findViewById(R.id.textViewGameAppTitle);
            final TextView packageName = child.findViewById(R.id.textViewGameAppPackageName);
            ImageView icon = child.findViewById(R.id.imageViewGameIcon);

            GameApp game = gameList.get(i);

            title.setText(game.getGameName());
            packageName.setText(game.getPackageName());
            icon.setImageDrawable(game.getIcon());

            layout.addView(child);

            child.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    test(packageName.getText().toString());
                    //settingsManager.addGameApp(packageName.getText().toString());

                    gameListPopUp.dismiss();
                    addGameUI(packageName.getText().toString(), gameAppIndex);
                    //GameAppManager.launchGameApp(MainActivity.this,packageName.getText().toString());
                }
            });

            child = new Space(this);
            child.setMinimumHeight(10);

            layout.addView(child);

        }
        if(onlyAddGames){
            View lastChild = inflater.inflate(R.layout.no_game_app_item, null);
            layout.addView(lastChild);
            lastChild.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {

                    gameListPopUp.dismiss();
                    gameList = GameAppManager.getGameApps(MainActivity.this, false);
                    showGameListPopup(MainActivity.this, false, gameAppIndex);

                }
            });
        }

        gameListPopUp.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        gameListPopUp.show();
    }

    public void test(String str){
        Log.d("PackageName: ", str);
    }

    private void initializeOptions(){
        //Link option switches
        optionCheckboxes[0] = findViewById(R.id.checkBoxAggressive);
        optionCheckboxes[1] = findViewById(R.id.checkBoxMurderer);
        optionCheckboxes[2] = findViewById(R.id.checkBoxStockDPI);

        //Load their previous state:
        optionCheckboxes[0].setChecked(settingsManager.isLMKActivated());
        optionCheckboxes[1].setChecked(settingsManager.isMurderer());
        optionCheckboxes[2].setChecked(settingsManager.keepStockDPI());
    }

    public void setOptionsClickable(boolean state) {
        for (int i = 0; i < optionCheckboxes.length; i++) {
            optionCheckboxes[i].setClickable(state);
        }
        return;
    }

    private void setOptionsOnClickListener(){
        //If you have a non-rooted device, use the non rooted behavior instead
        if(settingsManager.isRoot()) {
            optionCheckboxes[0].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    settingsManager.setLMK(optionCheckboxes[0].isChecked());
                }
            });

            optionCheckboxes[1].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    settingsManager.setMurderer(optionCheckboxes[1].isChecked());
                }
            });
        }else{
            optionCheckboxes[0].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    optionCheckboxes[0].setChecked(false);
                    Toast.makeText(MainActivity.this, getString(R.string.no_permission_toast), Toast.LENGTH_SHORT).show();
                }
            });

            optionCheckboxes[1].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    optionCheckboxes[1].setChecked(false);
                    Toast.makeText(MainActivity.this, getString(R.string.no_permission_toast), Toast.LENGTH_SHORT).show();
                }
            });
        }

        optionCheckboxes[2].setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                settingsManager.setKeepStockDPI(optionCheckboxes[2].isChecked());
            }
        });
    }

    private void initializeRecentGames(){
        //Link recent games stuff
        recentGameAppTitle[0] = findViewById(R.id.textViewRecentGame1);
        recentGameAppTitle[1] = findViewById(R.id.textViewRecentGame2);
        recentGameAppTitle[2] = findViewById(R.id.textViewRecentGame3);
        recentGameAppTitle[3] = findViewById(R.id.textViewRecentGame4);
        recentGameAppTitle[4] = findViewById(R.id.textViewRecentGame5);
        recentGameAppTitle[5] = findViewById(R.id.textViewRecentGame6);

        recentGameAppLogo[0] = findViewById(R.id.imageViewRecentGame1);
        recentGameAppLogo[1] = findViewById(R.id.imageViewRecentGame2);
        recentGameAppLogo[2] = findViewById(R.id.imageViewRecentGame3);
        recentGameAppLogo[3] = findViewById(R.id.imageViewRecentGame4);
        recentGameAppLogo[4] = findViewById(R.id.imageViewRecentGame5);
        recentGameAppLogo[5] = findViewById(R.id.imageViewRecentGame6);

        loadRecentGamesUI();
    }

    private void loadRecentGamesUI(){
        //Now we need to load recent games
        for(int i=0; i<6; i++){
            recentGameApp[i] = settingsManager.getRecentGameApp(i+1);
            final int finalI = i;
            if(recentGameApp[i] != null) {
                recentGameAppTitle[i].setText(recentGameApp[i].getGameName());
                recentGameAppLogo[i].setImageDrawable(recentGameApp[i].getIcon());

                recentGameAppLogo[i].setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        GameAppManager.launchGameApp(MainActivity.this, recentGameApp[finalI].getPackageName());
                    }
                });
                recentGameAppLogo[i].setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View view) {
                        // Show actions menu for this game
                        showRecentGameActions(MainActivity.this, finalI);
                        return true;
                    }
                });
            }else{
                //No game yet, let's add a game
                recentGameAppTitle[i].setText(R.string.empty_recent_game);
                recentGameAppLogo[i].setImageDrawable(ContextCompat.getDrawable(MainActivity.this, R.drawable.empty_recent_game));

                recentGameAppLogo[i].setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showAddGame(true, finalI);
                    }
                });
            }
        }
        return;
    }

    private void setRecentGameAppClickable(boolean state){
        for(int i = 0; i<5; i++){
            recentGameAppLogo[i].setClickable(state);
        }
    }

    public float computeCoefficients(boolean computeWidth){
        if(computeWidth){
            //Compute the width coefficient
            return (float) (-settingsManager.getOriginalWidth()*0.005);
        }else{
            //Compute the height coefficient
            return (float) (-settingsManager.getOriginalHeight()*0.005);
        }
    }

    private void showResetPopup(){
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);

        // 2. Chain together various setter methods to set the dialog characteristics
        builder.setTitle(R.string.reset_popup_title)
                .setMessage(R.string.reset_popup_text)
                .setPositiveButton(R.string.reset_popup_positive_choice, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        GameAppManager.restoreOriginalLMK(MainActivity.this);
                        settingsManager.setScreenDimension(settingsManager.getOriginalHeight(), settingsManager.getOriginalWidth());

                    }
                })
                .setNegativeButton(R.string.reset_popup_negative_choice, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Log.d("NEGATIVE CHOICE BUTTON", "PRESSED");
                        dialog.dismiss();
                    }
                });

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void showNoRootPopup(){
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);

        // 2. Chain together various setter methods to set the dialog characteristics
        builder.setTitle(R.string.no_root_popup_title)
                .setMessage(R.string.no_root_popup_text)
                .setPositiveButton(R.string.no_root_popup_positive_choice, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        // Request Shizuku permission
                        rikka.shizuku.Shizuku.addRequestPermissionResultListener(shizukuPermissionResultListener);
                        rikka.shizuku.Shizuku.requestPermission(REQUEST_CODE_SHIZUKU);
                    }
                })
                .setNegativeButton(R.string.no_root_popup_negative_choice, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Log.d("NEGATIVE CHOICE BUTTON", "PRESSED");
                        dialog.dismiss();
                        finish();
                    }
                }).setCancelable(false);

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    // --- Shizuku helpers ---
    private void requestShizukuPermission() {
        if (Shizuku.isPreV11()) {
            showShizukuOutdatedDialog();
            return;
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            // App can proceed; set any internal flags if needed
            settingsManager.setRootState(true);
        } else {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionResultListener);
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU);
        }
    }

    private void openShizukuApp(Context context) {
        try {
            Intent intent = context.getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if (intent != null) {
                context.startActivity(intent);
            } else {
                Toast.makeText(context, "Shizuku app not installed", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void checkAndSetupShizuku(final Context context) {
        if (!Shizuku.pingBinder()) {
            new AlertDialog.Builder(context)
                    .setTitle("Shizuku Required")
                    .setMessage("This app needs Shizuku to work. Please start Shizuku and grant permission.")
                    .setPositiveButton("Open Shizuku", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            openShizukuApp(context);
                        }
                    })
                    .setNegativeButton(getString(R.string.action_retry), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            checkAndSetupShizuku(context);
                        }
                    })
                    .show();
        } else {
            requestShizukuPermission();
        }
    }

    private void showNoPermissionsPopup(){
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);

        // 2. Chain together various setter methods to set the dialog characteristics
        builder.setTitle(R.string.no_permission_popup_title)
                .setMessage(R.string.no_permission_popup_text)
                .setPositiveButton(R.string.no_permission_popup_positive_choice, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();

                        Uri url = Uri.parse(getString(R.string.link_to_setup));
                        Intent intent = new Intent(Intent.ACTION_VIEW, url);
                        if (intent.resolveActivity(getPackageManager()) != null) {
                            startActivity(intent);
                        }
                        finish();
                    }
                })
                .setNegativeButton(R.string.no_permission_popup_negative_choice, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Log.d("NEGATIVE CHOICE BUTTON", "PRESSED");
                        dialog.dismiss();
                        finish();
                    }
                });

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void showDisclaimerPopup(){
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);

        // 2. Chain together various setter methods to set the dialog characteristics
        builder.setTitle(R.string.disclaimer_popup_title)
                .setMessage(R.string.disclaimer_popup_text)
                .setPositiveButton(R.string.disclaimer_popup_positive_choice, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        //The user accepted, meaning he entered the app for the first time
                        settingsManager.initializeFirstLaunch();

                    }
                })
                .setNegativeButton(R.string.disclaimer_popup_negative_choice, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Log.d("NEGATIVE CHOICE BUTTON", "PRESSED");
                        dialog.dismiss();
                        finish();
                    }
                }).setCancelable(false);

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    void showRemoveGamePopup(Context context, final int gameAppIndex){
        final Dialog gameListPopUp = new Dialog(this);

        final int xScreen = context.getResources().getDisplayMetrics().widthPixels;
        final int yScreen = context.getResources().getDisplayMetrics().heightPixels;

        gameListPopUp.setContentView(R.layout.add_game_layout);
        gameListPopUp.getWindow().setLayout((int) Math.ceil(xScreen*0.90),(int) Math.min(Math.ceil(yScreen*0.85), 204*2 /*204 x number of items*/) );//The magic number 200 correspond to one GameApp item + one space

        LinearLayout layout = (LinearLayout) gameListPopUp.findViewById(R.id.gameListLayout);
        LayoutInflater inflater = (LayoutInflater) this.getSystemService(LAYOUT_INFLATER_SERVICE);

        //First the GameApp to show details
        View child = inflater.inflate(R.layout.game_app_item, null);
        TextView title = child.findViewById(R.id.textViewGameAppTitle);
        TextView packageName = child.findViewById(R.id.textViewGameAppPackageName);
        ImageView icon = child.findViewById(R.id.imageViewGameIcon);

        GameApp game = settingsManager.getRecentGameApp(gameAppIndex+1);

        title.setText(game.getGameName());
        packageName.setText(game.getPackageName());
        icon.setImageDrawable(game.getIcon());

        layout.addView(child);

        //Then a space
        child = new Space(this);
        child.setMinimumHeight(10);

        layout.addView(child);

        //Then the remove from list button
        child = inflater.inflate(R.layout.detail_item, null);
        title = child.findViewById(R.id.textViewGameAppTitle);
        packageName = child.findViewById(R.id.textViewGameAppPackageName);

        title.setText(getString(R.string.remove_popup_title));
        packageName.setText(getString(R.string.remove_popup_text));

        layout.addView(child);

        child.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                removeGameUI(gameAppIndex);
                gameListPopUp.dismiss();
            }
        });

        gameListPopUp.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        gameListPopUp.show();
    }

    private void showAddGame(final boolean onlyAddGames, final int gameAppIndex){
        final AlertDialog loadingDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.loading_games_title)
                .setMessage(R.string.loading_games_message)
                .setView(new ProgressBar(this))
                .setCancelable(false)
                .create();
        loadingDialog.show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<GameApp> loaded = GameAppManager.getGameApps(MainActivity.this, onlyAddGames);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        gameList = loaded;
                        loadingDialog.dismiss();
                        showGameListPopup(MainActivity.this, onlyAddGames, gameAppIndex);
                    }
                });
            }
        }).start();
    }

    private void showRecentGameActions(final Context context, final int gameAppIndex) {
        final GameApp game = settingsManager.getRecentGameApp(gameAppIndex + 1);
        if (game == null) {
            return;
        }
        final String packageName = game.getPackageName();
        final String[] actions = new String[]{
                getString(R.string.game_action_launch),
                getString(R.string.game_action_remove),
                getString(R.string.game_action_info),
                getString(R.string.game_action_uninstall)
        };
        new AlertDialog.Builder(context)
                .setTitle(R.string.dialog_title_game_actions)
                .setItems(actions, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0:
                                GameAppManager.launchGameApp(MainActivity.this, packageName);
                                break;
                            case 1:
                                removeGameUI(gameAppIndex);
                                break;
                            case 2:
                                Intent infoIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                                infoIntent.setData(Uri.fromParts("package", packageName, null));
                                startActivity(infoIntent);
                                break;
                            case 3:
                                Intent uninstallIntent = new Intent(Intent.ACTION_DELETE);
                                uninstallIntent.setData(Uri.parse("package:" + packageName));
                                startActivity(uninstallIntent);
                                break;
                        }
                    }
                })
                .show();
    }

    private void showShizukuOutdatedDialog() {
        new AlertDialog.Builder(MainActivity.this)
                .setTitle(R.string.shizuku_outdated_title)
                .setMessage(R.string.shizuku_outdated_message)
                .setPositiveButton(R.string.action_open_shizuku, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        openShizukuApp(MainActivity.this);
                    }
                })
                .setNegativeButton(R.string.action_quit, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        finish();
                    }
                })
                .setCancelable(false)
                .show();
    }

    private void showShizukuDisconnectedDialog() {
        new AlertDialog.Builder(MainActivity.this)
                .setTitle(R.string.shizuku_disconnected_title)
                .setMessage(R.string.shizuku_disconnected_message)
                .setPositiveButton(R.string.action_open_shizuku, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        openShizukuApp(MainActivity.this);
                    }
                })
                .setNegativeButton(R.string.action_retry, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        checkAndSetupShizuku(MainActivity.this);
                    }
                })
                .show();
    }

    private void addGameUI(String packageName, int index){
        settingsManager.addGameApp(packageName, index);
        loadRecentGamesUI();
    }

    private void removeGameUI(int index){
        settingsManager.removeGameApp(index);
        loadRecentGamesUI();
    }

    @Override
    public void onBackPressed() {
        if (settingsShown){
            //Simulate a button click on the setting switch button
            settingsSwitch.performClick();
            return;
        }
        super.onBackPressed();
    }
}


