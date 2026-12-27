# Keep MainActivity and its click handlers if referenced from XML
-keepclassmembers class com.cutbypham.tinycalc.MainActivity {
    public void *(android.view.View);
}
