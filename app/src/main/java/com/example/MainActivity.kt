package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FrameRepository
import com.example.model.FrameProduct
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.FrameCustomizerScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.WorkersScreen
import com.example.ui.theme.FrameMemoryTheme
import com.example.ui.theme.GalleryObsidian
import com.example.ui.theme.WarmBrassGold
import com.example.ui.viewmodel.FrameStoreViewModel
import com.example.util.FormatUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class MainTab {
    SHOP, CART, WALLET, ORDERS, WORKERS
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FrameMemoryTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            FrameStoreShell(
                currentUserId = user.uid,
                currentUserEmail = user.email ?: "",
                isEmailVerified = user.isEmailVerified,
                displayName = user.displayName ?: ""
            )
        }
    }
}

@Composable
private fun FrameStoreShell(
    currentUserId: String,
    currentUserEmail: String,
    isEmailVerified: Boolean,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FrameStoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FrameStoreViewModel(
                    repository = FrameRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    isEmailVerified = isEmailVerified,
                    displayName = displayName
                )
            }
        }
    )

    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val pricingConfig by viewModel.pricingConfigState.collectAsStateWithLifecycle()
    val coupons by viewModel.couponsState.collectAsStateWithLifecycle()
    val wallet by viewModel.walletState.collectAsStateWithLifecycle()
    val walletTransactions by viewModel.walletTransactionsState.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrdersState.collectAsStateWithLifecycle()
    val staffOrdersState by viewModel.staffOrdersState.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val isStaff by viewModel.isStaff.collectAsStateWithLifecycle()
    val isProcessingOrder by viewModel.isProcessingOrder.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.SHOP) }
    var customizingProduct by remember { mutableStateOf<FrameProduct?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (currentTab != MainTab.SHOP && customizingProduct == null) {
        BackHandler { currentTab = MainTab.SHOP }
    }

    val cartBadgeCount = remember(cartItems) { cartItems.sumOf { it.qty } }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GalleryObsidian)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Canvas(modifier = Modifier.size(28.dp)) {
                            val stroke = 3.dp.toPx()
                            drawRect(
                                color = WarmBrassGold,
                                topLeft = Offset(stroke / 2, stroke / 2),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke)
                            )
                            drawRect(
                                color = WarmBrassGold.copy(alpha = 0.22f),
                                topLeft = Offset(stroke + 3.dp.toPx(), stroke + 3.dp.toPx()),
                                size = Size(
                                    size.width - (stroke + 3.dp.toPx()) * 2,
                                    size.height - (stroke + 3.dp.toPx()) * 2
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.brand_full_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = WarmBrassGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isStaff) {
                                Text(
                                    text = "Studio Staff Enabled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFAEC0C7),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = WarmBrassGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clickable { currentTab = MainTab.WALLET }
                                .testTag("topbar_wallet_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = "Wallet Balance",
                                    tint = WarmBrassGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = FormatUtils.formatInr(wallet.balance),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarmBrassGold
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                signOutUser(credentialManager = credentialManager, scope = scope)
                            },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = stringResource(R.string.sign_out),
                                tint = WarmBrassGold
                            )
                        }
                    }
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    NavigationBarItem(
                        selected = currentTab == MainTab.SHOP,
                        onClick = { currentTab = MainTab.SHOP },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == MainTab.SHOP) {
                                    Icons.Rounded.Storefront
                                } else {
                                    Icons.Outlined.Storefront
                                },
                                contentDescription = stringResource(R.string.tab_shop)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_shop), maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("nav_tab_shop")
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.CART,
                        onClick = { currentTab = MainTab.CART },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (cartBadgeCount > 0) {
                                        Badge { Text("$cartBadgeCount") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (currentTab == MainTab.CART) {
                                        Icons.Rounded.ShoppingCart
                                    } else {
                                        Icons.Outlined.ShoppingCart
                                    },
                                    contentDescription = stringResource(R.string.tab_cart)
                                )
                            }
                        },
                        label = { Text(stringResource(R.string.tab_cart), maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("nav_tab_cart")
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.WALLET,
                        onClick = { currentTab = MainTab.WALLET },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == MainTab.WALLET) {
                                    Icons.Rounded.AccountBalanceWallet
                                } else {
                                    Icons.Outlined.AccountBalanceWallet
                                },
                                contentDescription = "Wallet"
                            )
                        },
                        label = { Text("Wallet", maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("nav_tab_wallet")
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.ORDERS,
                        onClick = { currentTab = MainTab.ORDERS },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == MainTab.ORDERS) {
                                    Icons.AutoMirrored.Rounded.ReceiptLong
                                } else {
                                    Icons.AutoMirrored.Outlined.ReceiptLong
                                },
                                contentDescription = stringResource(R.string.tab_orders)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_orders), maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("nav_tab_orders")
                    )
                    if (isStaff) {
                        NavigationBarItem(
                            selected = currentTab == MainTab.WORKERS,
                            onClick = { currentTab = MainTab.WORKERS },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == MainTab.WORKERS) {
                                        Icons.Rounded.Inventory2
                                    } else {
                                        Icons.Outlined.Inventory2
                                    },
                                    contentDescription = stringResource(R.string.tab_workers)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_workers), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("nav_tab_workers")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                ) {
                    when (currentTab) {
                        MainTab.SHOP -> ShopScreen(
                            productsState = productsState,
                            onCustomizeProduct = { customizingProduct = it }
                        )
                        MainTab.CART -> CartCheckoutScreen(
                            cartItems = cartItems,
                            coupons = coupons,
                            walletBalance = wallet.balance,
                            defaultCustomerName = displayName,
                            isProcessing = isProcessingOrder,
                            onChangeQty = viewModel::changeCartItemQty,
                            onPlaceOrder = { name, phone, fulfillment, address, slot, method, payStatus, vpa, txnRef, couponCode, couponDiscount, walletUsed, paid ->
                                viewModel.placeOrder(
                                    customerName = name,
                                    phone = phone,
                                    fulfillmentType = fulfillment,
                                    address = address,
                                    pickupSlot = slot,
                                    paymentMethod = method,
                                    paymentStatus = payStatus,
                                    upiVpa = vpa,
                                    upiTxnRef = txnRef,
                                    couponCode = couponCode,
                                    couponDiscount = couponDiscount,
                                    walletUsed = walletUsed,
                                    paid = paid,
                                    onOrderPlaced = {
                                        currentTab = MainTab.ORDERS
                                    }
                                )
                            }
                        )
                        MainTab.WALLET -> WalletScreen(
                            wallet = wallet,
                            transactions = walletTransactions
                        )
                        MainTab.ORDERS -> OrdersScreen(
                            ordersState = myOrdersState,
                            onSubmitUpiReference = viewModel::submitUpiReference,
                            onRequestReturn = viewModel::requestReturn
                        )
                        MainTab.WORKERS -> if (isStaff) {
                            WorkersScreen(
                                staffOrdersState = staffOrdersState,
                                productsState = productsState,
                                pricingConfig = pricingConfig,
                                coupons = coupons,
                                onAdvanceOrderStatus = viewModel::advanceOrderStatus,
                                onLogPayment = viewModel::logPaymentReceived,
                                onApproveReturnToWallet = viewModel::approveReturnAndRefundToWallet,
                                onAddWorkerCustomBuildToCart = { product, size, material, colorHex, matStyle, thickness, design, board, lamType, lamPrice, unitPrice, uri ->
                                    viewModel.addCustomizedFrameToCart(
                                        context = context,
                                        product = product,
                                        selectedSize = size,
                                        selectedMaterial = material,
                                        selectedColorHex = colorHex,
                                        matStyle = matStyle,
                                        frameThickness = thickness,
                                        frameDesign = design,
                                        boardType = board,
                                        laminationType = lamType,
                                        laminationPrice = lamPrice,
                                        unitPrice = unitPrice,
                                        photoUri = uri,
                                        onComplete = {
                                            currentTab = MainTab.CART
                                        }
                                    )
                                },
                                onUpdatePricing = viewModel::updatePricingConfig,
                                onSaveCoupon = viewModel::saveCoupon,
                                onToggleCouponActive = viewModel::toggleCouponActive,
                                onDeleteCoupon = viewModel::deleteCoupon,
                                onUpdateStock = viewModel::updateProductStock,
                                onAddProduct = viewModel::addProductDesign,
                                onDeleteProduct = viewModel::deleteProduct,
                                onSeedCatalog = viewModel::seedStarterCatalogAndCoupons
                            )
                        }
                    }
                }
            }
        }

        customizingProduct?.let { product ->
            FrameCustomizerScreen(
                product = product,
                pricingConfig = pricingConfig,
                onClose = { customizingProduct = null },
                onAddToCart = { size, material, colorHex, matStyle, thickness, design, board, lamType, lamPrice, unitPrice, uri ->
                    viewModel.addCustomizedFrameToCart(
                        context = context,
                        product = product,
                        selectedSize = size,
                        selectedMaterial = material,
                        selectedColorHex = colorHex,
                        matStyle = matStyle,
                        frameThickness = thickness,
                        frameDesign = design,
                        boardType = board,
                        laminationType = lamType,
                        laminationPrice = lamPrice,
                        unitPrice = unitPrice,
                        photoUri = uri,
                        onComplete = {
                            customizingProduct = null
                            currentTab = MainTab.CART
                        }
                    )
                }
            )
        }
    }
}
