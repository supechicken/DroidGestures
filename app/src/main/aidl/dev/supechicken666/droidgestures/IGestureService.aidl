package dev.supechicken666.droidgestures;

interface IGestureService {
    void destroy() = 16777114;
    void restart() = 1;
    void clearGestureAction() = 2;
    void setGestureAction(int fingerCount, int gestureType, int actionType, in String[] actionArgs) = 3;
}
