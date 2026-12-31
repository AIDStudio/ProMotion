package javax.swing

object SwingUtilities {
    fun invokeLater(block: () -> Unit) = hu.aidstudio.promotion.ios.Main.post(block)
    fun isEventDispatchThread(): Boolean = hu.aidstudio.promotion.ios.Main.isMain
}
