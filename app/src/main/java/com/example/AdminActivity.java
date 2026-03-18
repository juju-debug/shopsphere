package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.example.shopsphere.R;
import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends AppCompatActivity {

    // UI Elements
    private ListView ordersListView;
    private TextView statsTextView;
    private Button refreshButton, logoutButton;

    // Firebase
    private DatabaseReference ordersRef;

    // Adapter for list
    private ArrayAdapter<String> adapter;
    private List<String> ordersList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        // Initialize Firebase
        ordersRef = FirebaseDatabase.getInstance().getReference("orders");

        // Initialize UI
        ordersListView = findViewById(R.id.ordersListView);
        statsTextView = findViewById(R.id.statsTextView);
        refreshButton = findViewById(R.id.refreshButton);
        logoutButton = findViewById(R.id.logoutButton);

        // Setup orders list
        ordersList = new ArrayList<>();
        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                ordersList
        );
        ordersListView.setAdapter(adapter);

        // Load orders initially
        loadOrders();

        // Set button listeners
        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadOrders();
            }
        });

        // In AdminActivity.java (if in admin subpackage)
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FirebaseAuth.getInstance().signOut();

                Intent intent = new Intent(AdminActivity.this,
                        com.example.shopsphere.LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });

        // Show welcome message
        Toast.makeText(this,
                "👨‍💼 ADMIN DASHBOARD\nViewing orders in REAL-TIME",
                Toast.LENGTH_LONG).show();
    }

    private void loadOrders() {
        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                ordersList.clear();
                int totalOrders = 0;
                int pendingOrders = 0;
                int paidOrders = 0;
                double totalRevenue = 0.0;

                for (DataSnapshot orderSnapshot : dataSnapshot.getChildren()) {
                    totalOrders++;

                    // Get order data
                    String orderId = orderSnapshot.child("orderId").getValue(String.class);
                    String customer = orderSnapshot.child("customerName").getValue(String.class);
                    String address = orderSnapshot.child("address").getValue(String.class);
                    Long phoneQty = orderSnapshot.child("phoneQty").getValue(Long.class);
                    Long laptopQty = orderSnapshot.child("laptopQty").getValue(Long.class);
                    Long watchQty = orderSnapshot.child("watchQty").getValue(Long.class);
                    Double total = orderSnapshot.child("total").getValue(Double.class);
                    String status = orderSnapshot.child("status").getValue(String.class);
                    String payment = orderSnapshot.child("payment").getValue(String.class);
                    String timestamp = orderSnapshot.child("timestamp").getValue(String.class);

                    // Update stats
                    if ("PAID".equals(payment)) {
                        paidOrders++;
                        if (total != null) totalRevenue += total;
                    }
                    if ("PENDING".equals(status)) pendingOrders++;

                    // Format order for display
                    String orderDisplay = formatOrderForDisplay(
                            orderId, customer, address,
                            phoneQty, laptopQty, watchQty,
                            total, status, payment, timestamp
                    );

                    ordersList.add(0, orderDisplay); // Add newest first
                }

                // Update adapter
                adapter.notifyDataSetChanged();

                // Update statistics
                updateStatistics(totalOrders, pendingOrders, paidOrders, totalRevenue);

                // Show notification
                if (totalOrders > 0) {
                    Toast.makeText(AdminActivity.this,
                            "🔄 " + totalOrders + " orders loaded",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Toast.makeText(AdminActivity.this,
                        "Error loading orders: " + databaseError.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String formatOrderForDisplay(String orderId, String customer, String address,
                                         Long phoneQty, Long laptopQty, Long watchQty,
                                         Double total, String status, String payment,
                                         String timestamp) {
        StringBuilder sb = new StringBuilder();

        // Short order ID
        String shortId = orderId != null && orderId.length() > 8 ?
                orderId.substring(0, 8) + "..." : orderId;

        sb.append("🆔 ").append(shortId).append("\n");
        sb.append("👤 ").append(customer != null ? customer : "Customer").append("\n");
        sb.append("📍 ").append(address != null ? address : "No address").append("\n");

        // Products
        sb.append("📦 Items: ");
        if (phoneQty != null && phoneQty > 0) sb.append("Phone(").append(phoneQty).append(") ");
        if (laptopQty != null && laptopQty > 0) sb.append("Laptop(").append(laptopQty).append(") ");
        if (watchQty != null && watchQty > 0) sb.append("Watch(").append(watchQty).append(") ");
        sb.append("\n");

        // Amount and status
        if (total != null) {
            sb.append("💰 Ksh ").append(String.format("%.0f", total)).append("\n");
        }

        sb.append("⏰ ").append(timestamp != null ? timestamp : "").append("\n");
        sb.append("✅ ").append(status != null ? status : "PENDING");
        sb.append(" | 💳 ").append(payment != null ? payment : "NOT_PAID");
        sb.append("\n━━━━━━━━━━━━━━━━━━━━━━━━\n");

        return sb.toString();
    }

    private void updateStatistics(int total, int pending, int paid, double revenue) {
        String stats = "📊 REAL-TIME STATISTICS\n\n";
        stats += "📦 Total Orders: " + total + "\n";
        stats += "⏳ Pending: " + pending + "\n";
        stats += "✅ Paid: " + paid + "\n";
        stats += "💰 Revenue: Ksh " + String.format("%.0f", revenue) + "\n";
        stats += "\nOrders update automatically!";

        statsTextView.setText(stats);
    }
}
