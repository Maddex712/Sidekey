package dev.maddex.sidekey;
interface IControl {
    void destroy() = 16777114;
    boolean set(String key, String value) = 1;
    String networks(boolean rescan) = 2;
    String join(String ssid,int network,String security,String password) = 3;
    String bluetooth(String address,boolean connect) = 4;
    String metrics() = 5;
    String foreground() = 6;
    String record(int action) = 7;
    String tasks(int switchTo) = 8;
    boolean overviewKey(boolean dismiss) = 9;
}
