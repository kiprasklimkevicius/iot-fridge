package com.example.myfridge;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private TextView tvTemp, tvHum, tvDoor;
    private Button btnRefresh;
    private RecyclerView rv;
    private InventoryAdapter adapter;

    // Firebase
    private DatabaseReference foodRef;
    private DatabaseReference humRef;
    private DatabaseReference tempRef;
    private DatabaseReference doorRef;
    private final ChildEventListener latestTempListener =
            new ChildEventListener() {
                @Override
                public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                    tempRef.orderByKey().limitToLast(1).get().addOnSuccessListener(snap -> {
                        for (DataSnapshot tsNode : snap.getChildren()) {
                            Double v = tsNode.getValue(Double.class);
                            if (v != null) {
                                tvTemp.setText(MessageFormat.format("Temperature:  {0}°C", v));
                                CheckTemperature(v);
                                break;
                            }
                        }
                    });
                }
                @Override
                public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) {
                    onChildAdded(snapshot, previousChildName);
                }
                @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
                @Override public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) {}
                @Override public void onCancelled(@NonNull DatabaseError error) { Log.w("Firebase", "Temp listener cancelled", error.toException()); }
            };
    private final ChildEventListener latestHumListener =
            new ChildEventListener() {
                @Override
                public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                    humRef.orderByKey().limitToLast(1).get().addOnSuccessListener(snap -> {
                        for (DataSnapshot tsNode : snap.getChildren()) {
                            Double v = tsNode.getValue(Double.class);
                            if (v != null) {
                                tvHum.setText(MessageFormat.format("Humidity:         {0}%", v));
                                CheckHumidity(v);
                                break;
                            }
                        }
                    });
                }
                @Override
                public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) {
                    onChildAdded(snapshot, previousChildName);
                }
                @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
                @Override public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) {}
                @Override public void onCancelled(@NonNull DatabaseError error) { Log.w("Firebase", "Hum listener cancelled", error.toException()); }
            };
    private final ChildEventListener latestFoodListener =
            new ChildEventListener() {
                @Override
                public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                    foodRef.orderByKey().limitToLast(1).get().addOnSuccessListener(snap -> {
                        List<InventoryItem> items = new ArrayList<>();
                        for (DataSnapshot tsNode : snap.getChildren()) {
                            for (DataSnapshot itemSnap : tsNode.getChildren()) {
                                String name = itemSnap.child("food").getValue(String.class);
                                Long qty   = itemSnap.child("quantity").getValue(Long.class);
                                if (name != null && qty != null) {
                                    items.add(new InventoryItem(name, qty.intValue()));
                                }
                            }
                        }
                        adapter.Update(items);
                    });
                }
                @Override
                public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) {
                    onChildAdded(snapshot, previousChildName);
                }
                @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
                @Override public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) {}
                @Override public void onCancelled(@NonNull DatabaseError error) { Log.w("Firebase", "Food listener cancelled", error.toException()); }
            };

    private AlertDialog currentDialogue;
    private boolean boolShowTempAlert = true;
    private final double temperatureUpLimit = 22;
    private boolean boolShowHumAlert = true;
    private final double humidityUpLimit = 50;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        var database = FirebaseDatabase.getInstance();
        // Firebase
        var rootRef = database.getReference();
        foodRef = rootRef.child("food");
        tempRef = rootRef.child("temperature");
        humRef  = rootRef.child("humidity");
        doorRef = rootRef.child("door");

        tvTemp = findViewById(R.id.tvTemp);
        tvHum = findViewById(R.id.tvHum);
        tvDoor = findViewById(R.id.tvDoor);

        btnRefresh = findViewById(R.id.btnRefresh);
        btnRefresh.setOnClickListener(v -> fetchAll());

        adapter = new InventoryAdapter();
        rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        fetchAll();
        startListen();
    }

    private void fetchAll(){
        btnRefresh.setActivated(true);
        btnRefresh.setEnabled(false);

        var qFoodLatest = foodRef.orderByKey().limitToLast(1);
        var qTempLatest = tempRef.orderByKey().limitToLast(1);
        var qHumLatest  = humRef.orderByKey().limitToLast(1);
        var qDoorLatest = doorRef.orderByKey().limitToLast(1);

        Task<DataSnapshot> tFood = qFoodLatest.get();
        Task<DataSnapshot> tTemp = qTempLatest.get();
        Task<DataSnapshot> tHum  = qHumLatest.get();
        Task<DataSnapshot> tDoor = qDoorLatest.get();

        Tasks.whenAllSuccess(tFood, tTemp, tHum, tDoor).addOnSuccessListener(results -> {
            // When all success, update one by one
            // food list
            List<InventoryItem> items = new ArrayList<>();
            DataSnapshot foodSnap = tFood.getResult();
            if (foodSnap != null && foodSnap.hasChildren()) {
                for (DataSnapshot tsNode : foodSnap.getChildren()) {
                    for (DataSnapshot itemSnap : tsNode.getChildren()) {
                        String name = itemSnap.child("food").getValue(String.class);
                        Long qty   = itemSnap.child("quantity").getValue(Long.class);
                        if (name != null && qty != null) {
                            items.add(new InventoryItem(name, qty.intValue()));
                        }
                    }
                }
            }
            adapter.Update(items);

            // temp
            DataSnapshot tempSnap = tTemp.getResult();
            if (tempSnap != null && tempSnap.hasChildren()) {
                for (DataSnapshot tsNode : tempSnap.getChildren()) {
                    Double tempVal = tsNode.getValue(Double.class);
                    if (tempVal != null) {
                        tvTemp.setText(MessageFormat.format("Temperature:  {0}°C", tempVal));
                        CheckTemperature(tempVal);
                        break;
                    }
                }
            } else {
                tvTemp.setText("Temperature:  --°C");
            }

            // Hum
            DataSnapshot humSnap = tHum.getResult();
            if (humSnap != null && humSnap.hasChildren()) {
                for (DataSnapshot tsNode : humSnap.getChildren()) {
                    Double humVal = tsNode.getValue(Double.class);
                    if (humVal != null) {
                        tvHum.setText(MessageFormat.format("Humidity:         {0}%", humVal));
                        CheckHumidity(humVal);
                        break;
                    }
                }
            } else {
                tvHum.setText("Humidity:         --%");
            }

            // Door
            DataSnapshot doorSnap = tDoor.getResult();
            if (doorSnap != null && doorSnap.hasChildren()) {
                for (DataSnapshot tsNode : doorSnap.getChildren()) {
                    String state = tsNode.child("state").getValue(String.class);
                    String latest = tsNode.child("latest").getValue(String.class);
                    if (state != null && latest != null) {
                        tvDoor.setText(MessageFormat.format("Door State:   {0}\nLatest Open: {1}", state, getHourMinute(latest)));
                        break;
                    }
                }
            } else {
                tvDoor.setText("Door: ----(--:--)");
            }

            btnRefresh.setActivated(false);
            btnRefresh.setEnabled(true);
        }).addOnFailureListener(e -> {
            Log.e("Firebase", "fetchAll failed", e);
            btnRefresh.setActivated(false);
            btnRefresh.setEnabled(true);
        });
    }

    private void startListen()
    {
        tempRef.addChildEventListener(latestTempListener);
        humRef.addChildEventListener(latestHumListener);
        foodRef.addChildEventListener(latestFoodListener);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (latestTempListener != null) tempRef.removeEventListener(latestTempListener);
        if (latestHumListener  != null) humRef.removeEventListener(latestHumListener);
        if (latestFoodListener != null) foodRef.removeEventListener(latestFoodListener);
    }

    private static String getHourMinute(String timestamp) {
        try {
            long timeMillis = Long.parseLong(timestamp);
            Date date = new Date(timeMillis);
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
            return sdf.format(date);
        } catch (NumberFormatException e) {
            return "";
        }
    }

    private void CheckTemperature(double value) {
        if(boolShowTempAlert && value >= temperatureUpLimit){
            ShowAlert("Alert", "Temperature is higher than safe value!");
            boolShowTempAlert = false;
        }
        if(!boolShowTempAlert && value < temperatureUpLimit){
            boolShowTempAlert = true;
        }
    }

    private void CheckHumidity(double value) {
        if(boolShowHumAlert && value >= humidityUpLimit){
            ShowAlert("Alert", "Humidity is higher than safe value!");
            boolShowHumAlert = false;
        }
        if(!boolShowHumAlert && value < humidityUpLimit){
            boolShowHumAlert = true;
        }
    }

    private void ShowAlert(String title, String message) {
        if ( currentDialogue!=null && currentDialogue.isShowing()) return;
        currentDialogue = new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setOnDismissListener(d -> currentDialogue = null)
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                })
                .show();
    }
}