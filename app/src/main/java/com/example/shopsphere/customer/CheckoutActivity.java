package com.example.shopsphere.customer;

import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.shopsphere.R;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CheckoutActivity extends AppCompatActivity {

    private TextInputEditText customerName, deliveryAddress;
    private Button placeOrderButton;

    private DatabaseReference ordersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        // Initialize Firebase
        ordersRef = FirebaseDatabase.getInstance().getReference("orders");

        // Initialize UI
        customerName = findViewById(R.id.customer_name);
        deliveryAddress = findViewById(R.id.delivery_address);
        placeOrderButton = findViewById(R.id.place_order_button);

        // Place order button
        placeOrderButton.setOnClickListener(v -> placeOrder());
    }

    private void placeOrder() {
        String name = customerName.getText().toString().trim();
        String address = deliveryAddress.getText().toString().trim();

        if (name.isEmpty() || address.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create a new order object
        String orderId = ordersRef.push().getKey();
        Map<String, Object> order = new HashMap<>();
        order.put("orderId", orderId);
        order.put("customerName", name);
        order.put("address", address);
        order.put("timestamp", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
        order.put("status", "PENDING");
        order.put("payment", "NOT_PAID");

        // You would typically get these values from the cart
        order.put("phoneQty", 1);
        order.put("laptopQty", 0);
        order.put("watchQty", 0);
        order.put("total", 60000.0);

        // Save to Firebase
        if (orderId != null) {
            ordersRef.child(orderId).setValue(order).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(CheckoutActivity.this, "Order placed successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(CheckoutActivity.this, "Failed to place order", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
