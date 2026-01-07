package com.example.myfridge;

public class InventoryItem {
    public String name;
    public int count;

    public InventoryItem(String name, int count){
        this.name = name;
        this.count = count;
    }

    public int GetImageNum(){
        switch (name)
        {
            case "apple":
                return R.drawable.ic_apple;
            case "banana":
                return R.drawable.ic_banana;
            case "durian":
                return R.drawable.ic_durian;
            case "clementine":
                return R.drawable.ic_clementine;
            case "default":
                return R.drawable.ic_unknown;
        }
        return R.drawable.ic_unknown;
    }
}
