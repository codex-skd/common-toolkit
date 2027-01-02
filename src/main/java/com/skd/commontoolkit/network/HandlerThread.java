package com.skd.commontoolkit.network;

/**
 * The thread on which a payload handler is executed.
 */
public enum HandlerThread {
    /** Run on the game's main thread. */
    MAIN,
    /** Run on the netty network thread. */
    NETWORK
}
