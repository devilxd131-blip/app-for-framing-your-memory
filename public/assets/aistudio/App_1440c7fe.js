// p, useState } from 'react';
import {
  SafeAreaView, View, Text, FlatList, TouchableOpacity, TextInput,
  StyleSheet, Alert, Image, ActivityIndicator,
} from 'react-native';
import { initializeApp } from 'firebase/app';
import {
  getAuth, onAuthStateChanged, signInWithEmailAndPassword,
  createUserWithEmailAndPassword, signOut,
} from 'firebase/auth';
import {
  getFirestore, collection, onSnapshot, addDoc, query, where, serverTimestamp, doc, getDoc, updateDoc, deleteDoc, runTransaction,
} from 'firebase/firestore';
import { getStorage, ref, uploadBytes, getDownloadURL } from 'firebase/storage';
import { StripeProvider, useStripe } from '@stripe/stripe-react-native';
import * as ImagePicker from 'expo-image-picker';
import * as ImageManipulator from 'expo-image-manipulator';
import { WebView } from 'react-native-webview';
import { Modal, Linking } from 'react-native';

// ---- 1. Fill these in --------------------------------------------------
const firebaseConfig = {
  apiKey: 'YOUR_KEY', authDomain: 'YOUR_APP.firebaseapp.com', projectId: 'YOUR_PROJECT',
  storageBucket: 'YOUR_APP.appspot.com', messagingSenderId: '000', appId: 'YOUR_APP_ID',
};
const STRIPE_PUBLISHABLE_KEY = 'pk_test_YOUR_KEY';
const API_URL = 'https://your-server.example.com'; // must expose POST /create-payment-intent
// ------------------------------------------------------------------------

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);
const storage = getStorage(app);

const C = { bg: '#F2F4F3', ink: '#1E2A2E', mute: '#6B7A7F', line: '#D5DBDA', accent: '#1B6FA8', night: '#02020c', gold: '#F5B335' };
const APP_NAME = 'Frame Your Memory';
const LOGO = require('./assets/logo.png');
const MARK = require('./assets/logo-mark.png');
const STEPS = ['Placed', 'Packed', 'Shipped', 'Delivered'];
const money = (n) => `$${Number(n).toFixed(2)}`;

// ---------- Login / sign up ----------
function Auth() {
  const [email, setEmail] = useState('');
  const [pw, setPw] = useState('');
  const [signup, setSignup] = useState(false);
  const go = async () => {
    try {
      signup
        ? await createUserWithEmailAndPassword(auth, email.trim(), pw)
        : await signInWithEmailAndPassword(auth, email.trim(), pw);
    } catch (e) {
      Alert.alert('Could not sign in', e.message);
    }
  };
  return (
    <View style={{ padding: 24, flex: 1, justifyContent: 'center' }}>
      <Image source={LOGO} style={s.logoBig} resizeMode="contain" />
      <Text style={[s.meta, { marginBottom: 20, textAlign: 'center', color: '#9FB0B5' }]}>{signup ? 'Create your account' : 'Log in to order'}</Text>
      <TextInput style={s.input} placeholder="Email" autoCapitalize="none" keyboardType="email-address" value={email} onChangeText={setEmail} />
      <TextInput style={s.input} placeholder="Password (6+ characters)" secureTextEntry value={pw} onChangeText={setPw} />
      <TouchableOpacity style={s.buy} onPress={go}><Text style={s.buyText}>{signup ? 'Sign up' : 'Log in'}</Text></TouchableOpacity>
      <TouchableOpacity onPress={() => setSignup(!signup)}>
        <Text style={[s.link, { textAlign: 'center', marginTop: 16, color: C.gold }]}>
          {signup ? 'I already have an account' : 'Create an account'}
        </Text>
      </TouchableOpacity>
    </View>
  );
}

// ---------- 3D preview + photo upload ----------
const sizeOf = (product) => (product.size.match(/[\d.]+/g) || [8, 10]).map(Number);

function previewHtml(product, photo) {
  const [a, b] = sizeOf(product);
  const w = a * 0.22, h = b * 0.22;
  return `<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;background:#E4E9E7;overflow:hidden;touch-action:none}</style></head><body>
<script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js"></script>
<script>
const w=${w},h=${h},t=0.16,d=0.16,m=0.2,color='${product.color || '#6B4A32'}',photo=${JSON.stringify(photo || '')};
const R=new THREE.WebGLRenderer({antialias:true});R.setPixelRatio(devicePixelRatio);R.setSize(innerWidth,innerHeight);document.body.appendChild(R.domElement);
const S=new THREE.Scene(),C=new THREE.PerspectiveCamera(35,innerWidth/innerHeight,.1,100);C.position.z=Math.max(w,h)*3.2;
S.add(new THREE.AmbientLight(0xffffff,.75));const L=new THREE.DirectionalLight(0xffffff,.8);L.position.set(2,3,5);S.add(L);
const G=new THREE.Group();S.add(G);
const fm=new THREE.MeshStandardMaterial({color:color,roughness:.5});
function box(x,y,z,X,Y,Z,mat){const o=new THREE.Mesh(new THREE.BoxGeometry(X,Y,Z),mat);o.position.set(x,y,z);G.add(o);}
function plane(W,H,z,mat){const o=new THREE.Mesh(new THREE.PlaneGeometry(W,H),mat);o.position.z=z;G.add(o);}
box(0,h/2-t/2,0,w,t,d,fm);box(0,-h/2+t/2,0,w,t,d,fm);
box(-w/2+t/2,0,0,t,h-2*t,d,fm);box(w/2-t/2,0,0,t,h-2*t,d,fm);
box(0,0,-d/2+.01,w,h,.02,new THREE.MeshStandardMaterial({color:0x2b2b2b}));
plane(w-2*t,h-2*t,-d/2+.03,new THREE.MeshStandardMaterial({color:0xf5f4ef}));
const pw=w-2*t-2*m,ph=h-2*t-2*m,pm=new THREE.MeshBasicMaterial({color:0xc9d3d0});
plane(pw,ph,-d/2+.04,pm);
if(photo){new THREE.TextureLoader().load(photo,function(tx){
  const ia=tx.image.width/tx.image.height,pa=pw/ph;
  if(ia>pa){tx.repeat.x=pa/ia;tx.offset.x=(1-tx.repeat.x)/2;}else{tx.repeat.y=ia/pa;tx.offset.y=(1-tx.repeat.y)/2;}
  pm.map=tx;pm.color.set(0xffffff);pm.needsUpdate=true;});}
plane(w-2*t,h-2*t,d/2-.02,new THREE.MeshPhysicalMaterial({transparent:true,opacity:.1,roughness:0,color:0xffffff}));
let rx=0,ry=0,drag=false,touched=false,lx=0,ly=0;
addEventListener('pointerdown',e=>{drag=touched=true;lx=e.clientX;ly=e.clientY;});
addEventListener('pointerup',()=>{drag=false;});
addEventListener('pointermove',e=>{if(!drag)return;ry+=(e.clientX-lx)*.01;rx+=(e.clientY-ly)*.01;lx=e.clientX;ly=e.clientY;
  rx=Math.max(-.6,Math.min(.6,rx));ry=Math.max(-1.1,Math.min(1.1,ry));});
(function loop(tm){requestAnimationFrame(loop);G.rotation.y=ry+(touched?0:Math.sin(tm/1500)*.3);G.rotation.x=rx;R.render(S,C);})(0);
</script></body></html>`;
}

function Customizer({ product, onClose, onAdd }) {
  const [uri, setUri] = useState(null);       // full-quality photo, used for printing
  const [preview, setPreview] = useState(null); // small copy, used only for the 3D view
  const [a, b] = sizeOf(product);

  const pick = async () => {
    const r = await ImagePicker.launchImageLibraryAsync({ mediaTypes: ['images'], allowsEditing: true, aspect: [a, b], quality: 1 });
    if (r.canceled) return;
    const small = await ImageManipulator.manipulateAsync(r.assets[0].uri, [{ resize: { width: 700 } }], { compress: 0.7, base64: true });
    setUri(r.assets[0].uri);
    setPreview('data:image/jpeg;base64,' + small.base64);
  };

  return (
    <Modal animationType="slide" onRequestClose={onClose}>
      <SafeAreaView style={s.screen}>
        <View style={s.header}>
          <Text style={s.title}>{product.name}</Text>
          <TouchableOpacity onPress={onClose}><Text style={s.link}>Close</Text></TouchableOpacity>
        </View>
        <View style={{ flex: 1, margin: 12, borderRadius: 12, overflow: 'hidden' }}>
          <WebView key={uri || 'empty'} originWhitelist={['*']} source={{ html: previewHtml(product, preview) }} style={{ flex: 1 }} />
        </View>
        <Text style={[s.meta, { textAlign: 'center' }]}>Drag to turn the frame. Your photo is cropped to fit.</Text>
        <View style={{ padding: 16 }}>
          <TouchableOpacity style={[s.buy, { backgroundColor: C.ink, marginBottom: 10 }]} onPress={pick}>
            <Text style={s.buyText}>{uri ? 'Change photo' : 'Choose your photo'}</Text>
          </TouchableOpacity>
          <TouchableOpacity style={[s.buy, !uri && { opacity: 0.4 }]} disabled={!uri} onPress={() => onAdd(product, uri)}>
            <Text style={s.buyText}>Add to cart · {money(product.price)}</Text>
          </TouchableOpacity>
        </View>
      </SafeAreaView>
    </Modal>
  );
}

// ---------- Shop with photos + search ----------
function Shop({ products, loading, add }) {
  const [q, setQ] = useState('');
  const list = products.filter((p) => `${p.name} ${p.size}`.toLowerCase().includes(q.toLowerCase()));
  return (
    <View style={{ flex: 1 }}>
      <TextInput style={[s.input, { margin: 12, marginBottom: 0 }]} placeholder="Search frames or sizes" value={q} onChangeText={setQ} />
      {loading ? <ActivityIndicator style={{ marginTop: 40 }} /> : (
        <FlatList
          data={list} numColumns={2} keyExtractor={(p) => p.id} contentContainerStyle={{ padding: 8 }}
          ListEmptyComponent={<Text style={s.empty}>No frames match "{q}".</Text>}
          renderItem={({ item }) => (
            <View style={s.card}>
              <Image source={{ uri: item.imageUrl }} style={s.photo} />
              <Text style={s.name}>{item.name}</Text>
              <Text style={s.meta}>{item.size}</Text>
              <View style={s.row}>
                <Text style={s.price}>{money(item.price)}</Text>
                {typeof item.stock === 'number' && item.stock <= 0
                  ? <Text style={s.out}>Out of stock</Text>
                  : <TouchableOpacity style={s.addBtn} onPress={() => add(item)}><Text style={s.addText}>Customize</Text></TouchableOpacity>}
              </View>
            </View>
          )}
        />
      )}
    </View>
  );
}

// ---------- Cart + Stripe payment ----------
function Cart({ products, cart, photos, change, done }) {
  const { initPaymentSheet, presentPaymentSheet } = useStripe();
  const [address, setAddress] = useState('');
  const [busy, setBusy] = useState(false);
  const [phone, setPhone] = useState('');
  const [method, setMethod] = useState('card'); // 'card' or 'cod' (pay on delivery)
  const items = products.filter((p) => cart[p.id]);
  const total = items.reduce((t, p) => t + p.price * cart[p.id], 0);

  const pay = async () => {
    if (!address.trim() || !phone.trim()) return Alert.alert('Add your details', 'Enter a phone number and delivery address first.');
    setBusy(true);
    try {
      // Upload each customer photo first, so we never take payment without the file.
      const urls = {};
      for (const p of items) {
        const blob = await (await fetch(photos[p.id])).blob();
        const file = ref(storage, `orders/${auth.currentUser.uid}/${Date.now()}-${p.id}.jpg`);
        await uploadBytes(file, blob);
        urls[p.id] = await getDownloadURL(file);
      }
      if (method === 'card') {
      const r = await fetch(`${API_URL}/create-payment-intent`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ amount: Math.round(total * 100), currency: 'usd' }),
      });
      const { clientSecret } = await r.json();
      const init = await initPaymentSheet({ paymentIntentClientSecret: clientSecret, merchantDisplayName: 'Frames' });
      if (init.error) throw new Error(init.error.message);
      const res = await presentPaymentSheet();
      if (res.error) {
        if (res.error.code !== 'Canceled') Alert.alert('Payment failed', res.error.message);
        return;
      }
      }
      await addDoc(collection(db, 'orders'), {
        uid: auth.currentUser.uid, address, total, status: 'Placed', createdAt: serverTimestamp(),
        phone, email: auth.currentUser.email,
        payment: method, paid: method === 'card', // for pay on delivery, mark paid: true yourself after you collect cash
        items: items.map((p) => ({ id: p.id, name: p.name, size: p.size, qty: cart[p.id], price: p.price, photoUrl: urls[p.id] })),
      });
      done();
    } catch (e) {
      Alert.alert('Something went wrong', e.message);
    } finally {
      setBusy(false);
    }
  };

  if (!items.length) return <Text style={s.empty}>Your cart is empty. Add a frame from the shop.</Text>;
  return (
    <FlatList
      data={items} keyExtractor={(p) => p.id} contentContainerStyle={{ padding: 16 }}
      renderItem={({ item }) => (
        <View style={s.line}>
          <View style={{ flex: 1 }}>
            <Text style={s.name}>{item.name}</Text>
            <Text style={s.meta}>{item.size} · {money(item.price)}</Text>
          </View>
          <TouchableOpacity style={s.qtyBtn} onPress={() => change(item.id, -1)}><Text>−</Text></TouchableOpacity>
          <Text style={s.qty}>{cart[item.id]}</Text>
          <TouchableOpacity style={s.qtyBtn} onPress={() => change(item.id, 1)}><Text>+</Text></TouchableOpacity>
        </View>
      )}
      ListFooterComponent={
        <View style={{ marginTop: 12 }}>
          <TextInput style={s.input} placeholder="Phone number" keyboardType="phone-pad" value={phone} onChangeText={setPhone} />
          <TextInput style={[s.input, { height: 80 }]} placeholder="Delivery address" multiline value={address} onChangeText={setAddress} />
          <View style={{ flexDirection: 'row', marginBottom: 6 }}>
            {[['card', 'Pay by card'], ['cod', 'Pay on delivery']].map(([k, label]) => (
              <TouchableOpacity key={k} onPress={() => setMethod(k)} style={[s.choice, method === k && s.choiceOn]}>
                <Text style={[s.tabText, method === k && { color: '#fff', fontWeight: '700' }]}>{label}</Text>
              </TouchableOpacity>
            ))}
          </View>
          <Text style={s.total}>Total {money(total)}</Text>
          <TouchableOpacity style={s.buy} onPress={pay} disabled={busy}>
            <Text style={s.buyText}>{busy ? 'Processing…' : method === 'card' ? `Pay ${money(total)}` : 'Place order'}</Text>
          </TouchableOpacity>
        </View>
      }
    />
  );
}

// ---------- Order tracking (updates live) ----------
function Orders() {
  const [orders, setOrders] = useState([]);
  useEffect(() => {
    const q = query(collection(db, 'orders'), where('uid', '==', auth.currentUser.uid));
    return onSnapshot(q, (snap) => {
      const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      rows.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      setOrders(rows);
    });
  }, []);
  if (!orders.length) return <Text style={s.empty}>No orders yet. Your orders will show here once you buy a frame.</Text>;
  return (
    <FlatList
      data={orders} keyExtractor={(o) => o.id} contentContainerStyle={{ padding: 16 }}
      renderItem={({ item }) => {
        const at = Math.max(0, STEPS.indexOf(item.status));
        return (
          <View style={[s.line, { flexDirection: 'column', alignItems: 'stretch' }]}>
            <Text style={s.name}>{item.items.map((i) => `${i.qty}× ${i.name}`).join(', ')}</Text>
            <Text style={s.meta}>{money(item.total)} · {item.address}</Text>
            <View style={{ flexDirection: 'row', marginTop: 12 }}>
              {STEPS.map((st, i) => (
                <View key={st} style={{ flex: 1, alignItems: 'center' }}>
                  <View style={[s.dot, i <= at && { backgroundColor: C.accent }]} />
                  <Text style={[s.step, i === at && { color: C.ink, fontWeight: '700' }]}>{st}</Text>
                </View>
              ))}
            </View>
          </View>
        );
      }}
    />
  );
}

// ---------- Workers: see and manage ALL orders ----------
// Moves an order forward AND takes its frames out of stock, once only (guarded by `stockDeducted`).
// Designs with no stock number set are skipped.
function moveOrder(order, status) {
  return runTransaction(db, async (tx) => {
    const orderRef = doc(db, 'orders', order.id);
    const fresh = await tx.get(orderRef);
    if (fresh.data().stockDeducted) { tx.update(orderRef, { status }); return; }
    const refs = order.items.map((i) => doc(db, 'products', i.id));
    const snaps = await Promise.all(refs.map((r) => tx.get(r))); // all reads before any writes
    snaps.forEach((ps, n) => {
      const have = ps.exists() ? ps.data().stock : undefined;
      if (typeof have === 'number') tx.update(refs[n], { stock: Math.max(0, have - order.items[n].qty) });
    });
    tx.update(orderRef, { status, stockDeducted: true });
  });
}

function StaffOrders() {
  const [orders, setOrders] = useState([]);
  const [filter, setFilter] = useState('All');
  useEffect(() => onSnapshot(collection(db, 'orders'), (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    rows.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
    setOrders(rows);
  }), []);

  const update = (id, data) =>
    updateDoc(doc(db, 'orders', id), data).catch((e) => Alert.alert('Could not update', e.message));
  const setStatus = (o, st) =>
    st !== 'Placed' && !o.stockDeducted
      ? moveOrder(o, st).catch((e) => Alert.alert('Could not update order', e.message))
      : update(o.id, { status: st });
  const count = (f) => (f === 'All' ? orders.length : orders.filter((o) => o.status === f).length);
  const shown = filter === 'All' ? orders : orders.filter((o) => o.status === filter);
  const when = (o) => (o.createdAt ? new Date(o.createdAt.seconds * 1000).toLocaleString() : 'Just now');

  return (
    <View style={{ flex: 1 }}>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', padding: 12, paddingBottom: 4 }}>
        {['All', ...STEPS].map((f) => (
          <TouchableOpacity key={f} onPress={() => setFilter(f)} style={[s.chip, filter === f && s.choiceOn]}>
            <Text style={[s.tabText, filter === f && { color: '#fff', fontWeight: '700' }]}>{f} ({count(f)})</Text>
          </TouchableOpacity>
        ))}
      </View>
      <FlatList
        data={shown} keyExtractor={(o) => o.id} contentContainerStyle={{ padding: 12, paddingTop: 4 }}
        ListEmptyComponent={<Text style={s.empty}>No orders here yet.</Text>}
        renderItem={({ item }) => (
          <View style={[s.line, { flexDirection: 'column', alignItems: 'stretch' }]}>
            <Text style={s.name}>Order {item.id.slice(0, 6).toUpperCase()} · {item.status}</Text>
            <Text style={s.meta}>{when(item)}</Text>
            <Text style={[s.meta, { marginTop: 8 }]}>Customer: {item.email || 'no email'} · {item.phone || 'no phone'}</Text>
            <Text style={s.meta}>Deliver to: {item.address}</Text>
            <Text style={s.meta}>
              {item.payment === 'cod' ? 'Pay on delivery' : 'Card'} · {item.paid ? 'Paid' : 'Not paid yet'} · {money(item.total)}
            </Text>
            {item.items.map((i, n) => (
              <View key={n} style={{ flexDirection: 'row', alignItems: 'center', marginTop: 10 }}>
                {i.photoUrl ? <Image source={{ uri: i.photoUrl }} style={s.thumb} /> : <View style={s.thumb} />}
                <View style={{ flex: 1 }}>
                  <Text style={s.name}>{i.qty}× {i.name}</Text>
                  <Text style={s.meta}>{i.size || ''}</Text>
                </View>
                {i.photoUrl ? (
                  <TouchableOpacity style={s.sbtn} onPress={() => Linking.openURL(i.photoUrl)}>
                    <Text style={s.tabText}>Open photo</Text>
                  </TouchableOpacity>
                ) : null}
              </View>
            ))}
            <View style={{ flexDirection: 'row', flexWrap: 'wrap', marginTop: 4 }}>
              {STEPS.map((st) => (
                <TouchableOpacity key={st} onPress={() => setStatus(item, st)}
                  style={[s.sbtn, item.status === st && s.choiceOn]}>
                  <Text style={[s.tabText, item.status === st && { color: '#fff', fontWeight: '700' }]}>{st}</Text>
                </TouchableOpacity>
              ))}
              {!item.paid && (
                <TouchableOpacity style={s.sbtn} onPress={() => update(item.id, { paid: true })}>
                  <Text style={s.tabText}>Mark as paid</Text>
                </TouchableOpacity>
              )}
            </View>
          </View>
        )}
      />
    </View>
  );
}

// ---------- Workers: stock of frame designs (moulding) ----------
const LOW = 5; // at or below this many, a design is shown as "Low"
const kindOf = (p) => (typeof p.stock !== 'number' || p.stock > LOW ? 'In stock' : p.stock > 0 ? 'Low' : 'Out of stock');
const labelOf = (p) =>
  typeof p.stock !== 'number' ? ['Stock not set', C.mute]
  : p.stock <= 0 ? ['Out of stock', '#B3261E']
  : p.stock <= LOW ? [`Low: ${p.stock} left`, '#B26A00']
  : [`In stock: ${p.stock}`, C.accent];

function StaffStock() {
  const [items, setItems] = useState([]);
  const [filter, setFilter] = useState('All');
  const [adding, setAdding] = useState(false);
  const blank = { name: '', size: '', price: '', color: '', stock: '' };
  const [f, setF] = useState(blank);
  const [photo, setPhoto] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => onSnapshot(collection(db, 'products'), (snap) =>
    setItems(snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (a.name || '').localeCompare(b.name || '')))
  ), []);

  const fail = (e) => Alert.alert('Could not save', e.message);
  const cur = (p) => (typeof p.stock === 'number' ? p.stock : 0);
  const setStock = (p, n) => updateDoc(doc(db, 'products', p.id), { stock: Math.max(0, n) }).catch(fail);
  const remove = (p) => Alert.alert('Delete this design?', `${p.name} will be removed from the shop.`, [
    { text: 'Cancel', style: 'cancel' },
    { text: 'Delete', style: 'destructive', onPress: () => deleteDoc(doc(db, 'products', p.id)).catch(fail) },
  ]);
  const count = (k) => (k === 'All' ? items.length : items.filter((p) => kindOf(p) === k).length);
  const shown = filter === 'All' ? items : items.filter((p) => kindOf(p) === filter);
  const upd = (k) => (v) => setF({ ...f, [k]: v });

  const pickPhoto = async () => {
    const r = await ImagePicker.launchImageLibraryAsync({ mediaTypes: ['images'], quality: 0.8 });
    if (!r.canceled) setPhoto(r.assets[0].uri);
  };
  const save = async () => {
    if (!f.name.trim() || !f.size.trim() || !f.price || !photo) {
      return Alert.alert('Missing details', 'Add a name, size, price and photo.');
    }
    setSaving(true);
    try {
      const blob = await (await fetch(photo)).blob();
      const file = ref(storage, `products/${Date.now()}.jpg`);
      await uploadBytes(file, blob);
      await addDoc(collection(db, 'products'), {
        name: f.name.trim(), size: f.size.trim(), price: Number(f.price),
        color: f.color.trim() || '#6B4A32', stock: Number(f.stock) || 0,
        imageUrl: await getDownloadURL(file),
      });
      setF(blank); setPhoto(null); setAdding(false);
    } catch (e) { fail(e); } finally { setSaving(false); }
  };

  const header = (
    <View>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap' }}>
        {['All', 'In stock', 'Low', 'Out of stock'].map((k) => (
          <TouchableOpacity key={k} onPress={() => setFilter(k)} style={[s.chip, filter === k && s.choiceOn]}>
            <Text style={[s.tabText, filter === k && { color: '#fff', fontWeight: '700' }]}>{k} ({count(k)})</Text>
          </TouchableOpacity>
        ))}
      </View>
      <TouchableOpacity style={[s.buy, { backgroundColor: C.ink, marginBottom: 10 }]} onPress={() => setAdding(!adding)}>
        <Text style={s.buyText}>{adding ? 'Cancel' : '+ Add new design'}</Text>
      </TouchableOpacity>
      {adding && (
        <View style={{ marginBottom: 10 }}>
          <TextInput style={s.input} placeholder="Design name (e.g. Walnut Gallery)" value={f.name} onChangeText={upd('name')} />
          <TextInput style={s.input} placeholder="Size (e.g. 8×10 in)" value={f.size} onChangeText={upd('size')} />
          <TextInput style={s.input} placeholder="Price" keyboardType="decimal-pad" value={f.price} onChangeText={upd('price')} />
          <TextInput style={s.input} placeholder="Frame color hex (e.g. #6B4A32)" autoCapitalize="none" value={f.color} onChangeText={upd('color')} />
          <TextInput style={s.input} placeholder="Pieces in stock" keyboardType="number-pad" value={f.stock} onChangeText={upd('stock')} />
          <TouchableOpacity style={[s.sbtn, { alignSelf: 'flex-start', marginTop: 0, marginBottom: 10 }]} onPress={pickPhoto}>
            <Text style={s.tabText}>{photo ? 'Change design photo' : 'Choose design photo'}</Text>
          </TouchableOpacity>
          {photo ? <Image source={{ uri: photo }} style={[s.photo, { marginBottom: 10 }]} /> : null}
          <TouchableOpacity style={s.buy} onPress={save} disabled={saving}>
            <Text style={s.buyText}>{saving ? 'Saving…' : 'Save design'}</Text>
          </TouchableOpacity>
        </View>
      )}
    </View>
  );

  return (
    <FlatList
      data={shown} keyExtractor={(p) => p.id} contentContainerStyle={{ padding: 12 }}
      ListHeaderComponent={header}
      ListEmptyComponent={<Text style={s.empty}>No designs here.</Text>}
      renderItem={({ item }) => {
        const [text, color] = labelOf(item);
        return (
          <View style={s.line}>
            <Image source={{ uri: item.imageUrl }} style={s.thumb} />
            <View style={{ flex: 1 }}>
              <Text style={s.name}>{item.name}</Text>
              <Text style={s.meta}>{item.size} · {money(item.price)}</Text>
              <Text style={{ color, fontWeight: '700', marginTop: 4 }}>{text}</Text>
            </View>
            <View style={{ alignItems: 'flex-end' }}>
              <View style={{ flexDirection: 'row', alignItems: 'center' }}>
                <TouchableOpacity style={s.qtyBtn} onPress={() => setStock(item, cur(item) - 1)}><Text>−</Text></TouchableOpacity>
                <TouchableOpacity style={[s.qtyBtn, { marginLeft: 6 }]} onPress={() => setStock(item, cur(item) + 1)}><Text>+</Text></TouchableOpacity>
                <TouchableOpacity style={[s.sbtn, { marginTop: 0 }]} onPress={() => setStock(item, cur(item) + 10)}>
                  <Text style={s.tabText}>+10</Text>
                </TouchableOpacity>
              </View>
              <TouchableOpacity onPress={() => remove(item)}>
                <Text style={[s.link, { color: '#B3261E', marginTop: 8 }]}>Delete</Text>
              </TouchableOpacity>
            </View>
          </View>
        );
      }}
    />
  );
}

function Workers() {
  const [view, setView] = useState('orders');
  return (
    <View style={{ flex: 1 }}>
      <View style={{ flexDirection: 'row', padding: 12, paddingBottom: 0 }}>
        {[['orders', 'Orders'], ['stock', 'Stock']].map(([k, label]) => (
          <TouchableOpacity key={k} onPress={() => setView(k)} style={[s.choice, view === k && s.choiceOn]}>
            <Text style={[s.tabText, view === k && { color: '#fff', fontWeight: '700' }]}>{label}</Text>
          </TouchableOpacity>
        ))}
      </View>
      {view === 'orders' ? <StaffOrders /> : <StaffStock />}
    </View>
  );
}

// ---------- App shell ----------
export default function App() {
  const [user, setUser] = useState(undefined); // undefined = still checking
  const [tab, setTab] = useState('shop');
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [cart, setCart] = useState({});
  const [custom, setCustom] = useState(null); // product being customized
  const [photos, setPhotos] = useState({});  // productId -> customer photo uri

  const [isStaff, setIsStaff] = useState(false);
  useEffect(() => onAuthStateChanged(auth, setUser), []);
  useEffect(() => { // a user is a worker if a document exists at staff/<their uid>
    if (!user) { setIsStaff(false); return; }
    getDoc(doc(db, 'staff', user.uid)).then((d) => setIsStaff(d.exists())).catch(() => setIsStaff(false));
  }, [user]);
  useEffect(() => {
    if (!user) return;
    return onSnapshot(collection(db, 'products'), (snap) => {
      setProducts(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
      setLoading(false);
    });
  }, [user]);

  const change = (id, d) => setCart((c) => {
    const n = { ...c };
    const prod = products.find((x) => x.id === id);
    const max = prod && typeof prod.stock === 'number' ? prod.stock : Infinity;
    const q = Math.min((n[id] || 0) + d, max);
    q <= 0 ? delete n[id] : (n[id] = q); return n;
  });
  const count = Object.values(cart).reduce((a, b) => a + b, 0);

  if (user === undefined) return <ActivityIndicator style={{ flex: 1 }} />;
  if (!user) return <SafeAreaView style={[s.screen, { backgroundColor: C.night }]}><Auth /></SafeAreaView>;

  return (
    <StripeProvider publishableKey={STRIPE_PUBLISHABLE_KEY}>
      <SafeAreaView style={[s.screen, { backgroundColor: C.night }]}>
        <View style={[s.header, s.brandBar]}>
          <View style={{ flexDirection: 'row', alignItems: 'center' }}>
            <Image source={MARK} style={s.mark} resizeMode="contain" />
            <Text style={s.brand}>{APP_NAME}</Text>
          </View>
          <TouchableOpacity onPress={() => signOut(auth)}><Text style={[s.link, { color: C.gold }]}>Log out</Text></TouchableOpacity>
        </View>
        <View style={{ flex: 1, backgroundColor: C.bg }}>
          {tab === 'shop' && <Shop products={products} loading={loading} add={setCustom} />}
          {tab === 'cart' && <Cart products={products} cart={cart} photos={photos} change={change}
            done={() => { setCart({}); setTab('orders'); Alert.alert('Order placed', 'Track it in the Orders tab.'); }} />}
          {tab === 'orders' && <Orders />}
          {tab === 'staff' && isStaff && <Workers />}
        </View>
        {custom && (
          <Customizer product={custom} onClose={() => setCustom(null)}
            onAdd={(p, uri) => { setPhotos((x) => ({ ...x, [p.id]: uri })); change(p.id, 1); setCustom(null); }} />
        )}
        <View style={s.tabs}>
          {[['shop', 'Shop'], ['cart', `Cart (${count})`], ['orders', 'Orders'], ...(isStaff ? [['staff', 'Workers']] : [])].map(([k, label]) => (
            <TouchableOpacity key={k} style={s.tab} onPress={() => setTab(k)}>
              <Text style={[s.tabText, tab === k && { color: C.accent, fontWeight: '700' }]}>{label}</Text>
            </TouchableOpacity>
          ))}
        </View>
      </SafeAreaView>
    </StripeProvider>
  );
}

const s = StyleSheet.create({
  screen: { flex: 1, backgroundColor: C.bg },
  header: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', padding: 16, paddingBottom: 4 },
  title: { fontSize: 26, fontWeight: '700', color: C.ink },
  link: { fontSize: 15, color: C.accent },
  card: { flex: 1, margin: 6, padding: 10, backgroundColor: '#fff', borderRadius: 10, borderWidth: 1, borderColor: C.line },
  photo: { height: 130, borderRadius: 6, backgroundColor: C.line },
  name: { marginTop: 8, fontSize: 15, fontWeight: '600', color: C.ink },
  meta: { fontSize: 13, color: C.mute, marginTop: 2 },
  row: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: 8 },
  price: { fontSize: 16, fontWeight: '700', color: C.ink },
  addBtn: { backgroundColor: C.accent, paddingHorizontal: 14, paddingVertical: 6, borderRadius: 6 },
  addText: { color: '#fff', fontWeight: '600' },
  line: { flexDirection: 'row', alignItems: 'center', backgroundColor: '#fff', padding: 12, borderRadius: 10, marginBottom: 8, borderWidth: 1, borderColor: C.line },
  qtyBtn: { width: 30, height: 30, borderRadius: 15, borderWidth: 1, borderColor: C.line, alignItems: 'center', justifyContent: 'center' },
  qty: { width: 28, textAlign: 'center', fontWeight: '600' },
  input: { backgroundColor: '#fff', borderWidth: 1, borderColor: C.line, borderRadius: 8, padding: 12, marginBottom: 10, fontSize: 15 },
  total: { fontSize: 20, fontWeight: '700', color: C.ink, marginVertical: 8 },
  buy: { backgroundColor: C.accent, padding: 14, borderRadius: 8, alignItems: 'center' },
  buyText: { color: '#fff', fontSize: 16, fontWeight: '700' },
  empty: { padding: 24, color: C.mute, fontSize: 15 },
  tabs: { flexDirection: 'row', borderTopWidth: 1, borderColor: C.line, backgroundColor: '#fff' },
  tab: { flex: 1, padding: 14, alignItems: 'center' },
  tabText: { color: C.mute, fontSize: 14 },
  dot: { width: 14, height: 14, borderRadius: 7, backgroundColor: C.line, marginBottom: 4 },
  step: { fontSize: 11, color: C.mute },
  choice: { flex: 1, padding: 12, borderWidth: 1, borderColor: C.line, borderRadius: 8, alignItems: 'center', marginRight: 8, backgroundColor: '#fff' },
  choiceOn: { backgroundColor: C.accent, borderColor: C.accent },
  chip: { paddingHorizontal: 12, paddingVertical: 8, borderWidth: 1, borderColor: C.line, borderRadius: 16, marginRight: 8, marginBottom: 8, backgroundColor: '#fff' },
  sbtn: { paddingVertical: 8, paddingHorizontal: 10, borderWidth: 1, borderColor: C.line, borderRadius: 6, marginRight: 6, marginTop: 8 },
  thumb: { width: 64, height: 64, borderRadius: 6, backgroundColor: C.line, marginRight: 10 },
  out: { color: '#B3261E', fontWeight: '600', fontSize: 13 },
  logoBig: { width: '100%', height: 300, marginBottom: 8 },
  brandBar: { backgroundColor: C.night, paddingTop: 8, paddingBottom: 10 },
  mark: { width: 64, height: 38, marginRight: 8 },
  brand: { fontSize: 19, fontWeight: '700', color: C.gold },
});
