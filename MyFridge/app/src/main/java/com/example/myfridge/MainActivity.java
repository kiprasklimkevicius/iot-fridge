package com.example.myfridge;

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
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private TextView tvTemp, tvHum;
    private Button btnRefresh;
    private RecyclerView rv;
    private InventoryAdapter adapter;

    // Firebase
    private DatabaseReference foodRef;
    private DatabaseReference humRef;
    private DatabaseReference tempRef;
    private final ChildEventListener latestTempListener =
            new ChildEventListener() {
                @Override
                public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                    tempRef.orderByKey().limitToLast(1).get().addOnSuccessListener(snap -> {
                        for (DataSnapshot tsNode : snap.getChildren()) {
                            Double v = tsNode.getValue(Double.class);
                            if (v != null) {
                                tvTemp.setText(MessageFormat.format("Temperature:  {0}°C", v));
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

        tvTemp = findViewById(R.id.text_temp);
        tvHum = findViewById(R.id.text_humi);

        btnRefresh = findViewById(R.id.btn_refresh);
        btnRefresh.setOnClickListener(v -> fetchAll());

        adapter = new InventoryAdapter();
        rv = findViewById(R.id.item_inventory);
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

        Task<DataSnapshot> tFood = qFoodLatest.get();
        Task<DataSnapshot> tTemp = qTempLatest.get();
        Task<DataSnapshot> tHum  = qHumLatest.get();

        Tasks.whenAllSuccess(tFood, tTemp, tHum).addOnSuccessListener(results -> {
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
                        break;
                    }
                }
            } else {
                tvHum.setText("Humidity:         --%");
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
}