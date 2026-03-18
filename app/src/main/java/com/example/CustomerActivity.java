package com.example;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;


import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.example.shopsphere.R;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class CustomerActivity extends AppCompatActivity {

    // UI Elements
    private Spinner smartphoneSpinner, laptopSpinner, watchSpinner;
    private EditText addressEditText;
    private Button placeOrderButton, payButton, logoutButton;
    private TextView summaryTextView;

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference ordersRef;

    // Current order info
    private String currentOrderId;
    private double orderTotal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        ordersRef = FirebaseDatabase.getInstance().getReference("orders");

        // Initialize UI elements
        smartphoneSpinner = findViewById(R.id.smartphoneSpinner);
        laptopSpinner = findViewById(R.id.laptopSpinner);
        watchSpinner = findViewById(R.id.watchSpinner);
        addressEditText = findViewById(R.id.addressEditText);
        placeOrderButton = findViewById(R.id.placeOrderButton);
        payButton = findViewById(R.id.payButton);
        logoutButton = findViewById(R.id.logoutButton);
        summaryTextView = findViewById(R.id.summaryTextView);

        // Setup quantity spinners (0-3)
        setupSpinners();

        // Set button listeners
        placeOrderButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                placeOrder();
            }
        });

        payButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                processPayment();
            }
        });

        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FirebaseAuth.getInstance().signOut();

                // Use full package path to LoginActivity
                Intent intent = new Intent(CustomerActivity.this,
                        com.example.shopsphere.LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });

        // Initially disable pay button
        payButton.setEnabled(false);

        // Pre-fill address for testing
        addressEditText.setText("USIU Campus, Thika Road, Nairobi");
    }

    private void setupSpinners() {
        // Create array with values 0-3
        String[] quantities = {"0", "1", "2", "3"};

        // Create adapter
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                quantities
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        // Apply to all spinners
        smartphoneSpinner.setAdapter(adapter);
        laptopSpinner.setAdapter(adapter);
        watchSpinner.setAdapter(adapter);

        // Set default to 0
        smartphoneSpinner.setSelection(0);
        laptopSpinner.setSelection(0);
        watchSpinner.setSelection(0);
    }

    private void placeOrder() {
        // Get selected quantities
        int qtyPhone = Integer.parseInt(smartphoneSpinner.getSelectedItem().toString());
        int qtyLaptop = Integer.parseInt(laptopSpinner.getSelectedItem().toString());
        int qtyWatch = Integer.parseInt(watchSpinner.getSelectedItem().toString());

        // Get address
        String address = addressEditText.getText().toString().trim();

        // Validation
        if (address.isEmpty()) {
            Toast.makeText(this, "Please enter delivery address", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if at least one product is selected
        if (qtyPhone == 0 && qtyLaptop == 0 && qtyWatch == 0) {
            Toast.makeText(this, "Please select at least one product", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check maximum 3 different products
        int differentProducts = 0;
        if (qtyPhone > 0) differentProducts++;
        if (qtyLaptop > 0) differentProducts++;
        if (qtyWatch > 0) differentProducts++;

        if (differentProducts > 3) {
            Toast.makeText(this, "Maximum 3 different products allowed", Toast.LENGTH_SHORT).show();
            return;
        }

        // Calculate prices
        double phonePrice = 15000.0;
        double laptopPrice = 45000.0;
        double watchPrice = 8000.0;

        orderTotal = (qtyPhone * phonePrice) +
                (qtyLaptop * laptopPrice) +
                (qtyWatch * watchPrice);

        // Generate order ID
        currentOrderId = UUID.randomUUID().toString();

        // Get current user
        FirebaseUser user = mAuth.getCurrentUser();
        String userId = user != null ? user.getUid() : "anonymous";
        String userEmail = user != null ? user.getEmail() : "guest";

        // Create timestamp
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date());

        // Create order data
        Map<String, Object> order = new HashMap<>();
        order.put("orderId", currentOrderId);
        order.put("userId", userId);
        order.put("userEmail", userEmail);
        order.put("customerName", userEmail.split("@")[0]); // Extract name from email
        order.put("address", address);
        order.put("phoneQty", qtyPhone);
        order.put("laptopQty", qtyLaptop);
        order.put("watchQty", qtyWatch);
        order.put("phonePrice", phonePrice);
        order.put("laptopPrice", laptopPrice);
        order.put("watchPrice", watchPrice);
        order.put("total", orderTotal);
        order.put("status", "PENDING");
        order.put("payment", "NOT_PAID");
        order.put("timestamp", timestamp);
        order.put("mpesaCode", "MP" + System.currentTimeMillis());

        // Save to Firebase
        ordersRef.child(currentOrderId).setValue(order)
                .addOnSuccessListener(aVoid -> {
                    // Show success message
                    showOrderSummary(qtyPhone, qtyLaptop, qtyWatch,
                            phonePrice, laptopPrice, watchPrice,
                            orderTotal, address, timestamp);

                    // Enable payment button
                    payButton.setEnabled(true);

                    Toast.makeText(CustomerActivity.this,
                            "✅ Order placed! Admin can see it now.",
                            Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(CustomerActivity.this,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void showOrderSummary(int phoneQty, int laptopQty, int watchQty,
                                  double phonePrice, double laptopPrice, double watchPrice,
                                  double total, String address, String timestamp) {
        StringBuilder summary = new StringBuilder();
        summary.append("📦 ORDER SUMMARY\n\n");
        summary.append("Order ID: ").append(currentOrderId.substring(0, 8)).append("...\n");
        summary.append("Time: ").append(timestamp).append("\n");
        summary.append("Address: ").append(address).append("\n\n");
        summary.append("ITEMS:\n");

        if (phoneQty > 0) {
            double itemTotal = phoneQty * phonePrice;
            summary.append("• Smartphone: ").append(phoneQty)
                    .append(" × Ksh ").append(String.format("%.0f", phonePrice))
                    .append(" = Ksh ").append(String.format("%.0f", itemTotal)).append("\n");
        }

        if (laptopQty > 0) {
            double itemTotal = laptopQty * laptopPrice;
            summary.append("• Laptop: ").append(laptopQty)
                    .append(" × Ksh ").append(String.format("%.0f", laptopPrice))
                    .append(" = Ksh ").append(String.format("%.0f", itemTotal)).append("\n");
        }

        if (watchQty > 0) {
            double itemTotal = watchQty * watchPrice;
            summary.append("• Smart Watch: ").append(watchQty)
                    .append(" × Ksh ").append(String.format("%.0f", watchPrice))
                    .append(" = Ksh ").append(String.format("%.0f", itemTotal)).append("\n");
        }

        summary.append("\n💰 TOTAL: Ksh ").append(String.format("%.0f", total)).append("\n");
        summary.append("📋 Status: Awaiting Payment\n");
        summary.append("\nClick 'PAY WITH MPESA' to complete");

        summaryTextView.setText(summary.toString());
    }

    private void processPayment() {
        // Simulate MPESA payment
        Toast.makeText(this,
                "📱 MPESA PAYMENT\n\n" +
                        "1. Sending payment request...\n" +
                        "2. Enter MPESA PIN on your phone\n" +
                        "3. Processing...\n" +
                        "4. ✅ Payment confirmed!\n\n" +
                        "Order status updated to PAID.",
                Toast.LENGTH_LONG).show();

        // Update order in Firebase
        Map<String, Object> updates = new HashMap<>();
        updates.put("payment", "PAID");
        updates.put("status", "PROCESSING");

        ordersRef.child(currentOrderId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    summaryTextView.append("\n\n✅ PAYMENT STATUS: COMPLETED");
                    payButton.setText("PAYMENT COMPLETE");
                    payButton.setEnabled(false);
                    payButton.setBackgroundColor(0xFF4CAF50); // Green

                    Toast.makeText(CustomerActivity.this,
                            "Payment successful! Order updated in database.",
                            Toast.LENGTH_SHORT).show();
                });
    }
}