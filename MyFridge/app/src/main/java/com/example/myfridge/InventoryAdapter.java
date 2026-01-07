package com.example.myfridge;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.VH> {
    private final List<InventoryItem> data = new ArrayList<>();

    public static class VH extends RecyclerView.ViewHolder {
        TextView text_type, text_count;
        ImageView img_item;
        VH(View v) {
            super(v);
            text_type = v.findViewById(R.id.tv_type);
            text_count = v.findViewById(R.id.tv_count);
            img_item = v.findViewById(R.id.img_item);
        }
    }


    @NonNull
    @Override public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_inventory, parent, false);
        return new VH(v);
    }


    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        InventoryItem item = data.get(pos);
        h.text_type.setText(item.name);
        h.text_count.setText(String.valueOf(item.count));
        h.img_item.setImageResource(item.GetImageNum());
    }

    @Override public int getItemCount() { return data.size(); }

    public void Update(List<InventoryItem> items){
        data.clear();
        data.addAll(items);
        notifyDataSetChanged();
    }
}
