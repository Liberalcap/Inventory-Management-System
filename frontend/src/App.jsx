import { useCallback, useEffect, useState } from 'react'

const API_URL = 'http://localhost:8080/api'

function Icon({ name, size = 20 }) {
  const paths = {
    box: <><path d="m3 7 9-4 9 4-9 4-9-4Z" /><path d="M3 7v10l9 4 9-4V7M12 11v10" /></>,
    layers: <><path d="m12 3 9 5-9 5-9-5 9-5Z" /><path d="m3 12 9 5 9-5M3 16l9 5 9-5" /></>,
    trend: <><path d="m3 17 6-6 4 4 8-9" /><path d="M15 6h6v6" /></>,
    arrow: <><path d="M7 7h10v10" /><path d="m7 17 10-10" /></>,
    plus: <><path d="M12 5v14M5 12h14" /></>,
    cart: <><path d="M3 3h2l2.4 11.4a2 2 0 0 0 2 1.6h8.8a2 2 0 0 0 2-1.6L22 8H6" /><circle cx="10" cy="21" r="1" /><circle cx="18" cy="21" r="1" /></>,
    refresh: <><path d="M20 7v5h-5M4 17v-5h5" /><path d="M5.6 9a7 7 0 0 1 11.6-2L20 12M4 12l2.8 5a7 7 0 0 0 11.6-2" /></>,
    pin: <><path d="M20 10c0 5-8 11-8 11S4 15 4 10a8 8 0 1 1 16 0Z" /><circle cx="12" cy="10" r="2.5" /></>,
    code: <><path d="m8 8-4 4 4 4M16 8l4 4-4 4M14 5l-4 14" /></>,
  }
  return (
    <svg aria-hidden="true" width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      {paths[name]}
    </svg>
  )
}

function ProductLabel({ product }) {
  if (!product) return <span className="empty-value">Waiting for inventory</span>
  return (
    <div className="product-label">
      <span className="product-avatar">{product.name.slice(0, 1).toUpperCase()}</span>
      <span><strong>{product.name}</strong><small>Product #{product.productId}</small></span>
    </div>
  )
}

function App() {
  const [inventory, setInventory] = useState(null)
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [addForm, setAddForm] = useState({ id: '', name: '', location: '', qty: '' })
  const [saleForm, setSaleForm] = useState({ id: '', location: '', qty: '' })

  const loadState = useCallback(async (background = false) => {
    if (background) setRefreshing(true)
    else setLoading(true)
    try {
      const response = await fetch(`${API_URL}/state`)
      if (!response.ok) throw new Error(`Inventory service returned ${response.status}.`)
      setInventory(await response.json())
      setError('')
    } catch (requestError) {
      setError(requestError.message === 'Failed to fetch'
        ? 'Could not reach the API. Start the Java backend on port 8080.'
        : requestError.message)
    } finally {
      setLoading(false)
      setRefreshing(false)
    }
  }, [])

  useEffect(() => {
    loadState()
    const timer = window.setInterval(() => loadState(true), 5000)
    return () => window.clearInterval(timer)
  }, [loadState])

  async function submitAction(event, action, values, reset) {
    event.preventDefault()
    setNotice('')
    setError('')
    try {
      const query = new URLSearchParams(values)
      const response = await fetch(`${API_URL}/${action}?${query}`, { method: 'POST' })
      const result = await response.json()
      if (!response.ok) throw new Error(result.error || `Request failed with status ${response.status}.`)
      setInventory(result)
      reset()
      setNotice(action === 'add' ? 'Inventory updated successfully.' : 'Sale recorded successfully.')
    } catch (requestError) {
      setError(requestError.message === 'Failed to fetch'
        ? 'Could not reach the API. Start the Java backend on port 8080.'
        : requestError.message)
    }
  }

  const products = inventory?.products ?? []
  const bucketEntries = inventory?.buckets ?? []

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#" aria-label="Stockroom dashboard">
          <span className="brand-mark"><Icon name="box" size={23} /></span>
          <span>stockroom<span className="brand-period">.</span></span>
        </a>
        <div className="sidebar-label">WORKSPACE</div>
        <a className="nav-item active" href="#overview"><Icon name="layers" /> Overview</a>
        <a className="nav-item" href="#inventory"><Icon name="box" /> Inventory <span className="nav-count">{products.length}</span></a>
        <a className="nav-item" href="#hash-table"><Icon name="code" /> Data structures</a>
        <div className="sidebar-bottom">
          <div className="course-badge">MCAL11 · ADVANCED DATA STRUCTURES</div>
          <div className="sidebar-status"><span className={`status-dot ${error ? 'offline' : ''}`} />{error ? 'API disconnected' : 'System operational'}</div>
          <div className="sidebar-caption">Inventory Management System<br />Core Java · React + Vite</div>
        </div>
      </aside>

      <main className="main-content" id="overview">
        <header className="topbar">
          <div className="breadcrumb">Workspace <span>/</span> <strong>Inventory overview</strong></div>
          <div className="topbar-right">
            <span className="live-indicator"><i /> Live system</span>
            <button className={`icon-button ${refreshing ? 'spinning' : ''}`} type="button" onClick={() => loadState(true)} aria-label="Refresh inventory"><Icon name="refresh" /></button>
            <div className="user-avatar">IM</div>
          </div>
        </header>

        <section className="page-heading">
          <div>
            <div className="eyebrow">INVENTORY CONTROL CENTER</div>
            <h1>Good morning<span className="heading-period">.</span></h1>
            <p>Track stock, record sales, and watch your data structures work in real time.</p>
          </div>
          <div className="updated-note"><span className="status-dot" /> Auto-sync every 5 seconds</div>
        </section>

        {error && <div className="alert error-alert" role="alert">{error}</div>}
        {notice && <div className="alert success-alert" role="status">{notice}</div>}

        <section className="log-banner" aria-live="polite">
          <div className="log-icon"><Icon name="code" size={19} /></div>
          <div className="log-content"><div className="log-heading"><span>DS EXECUTION LOG</span><span className="log-live"><i /> LIVE</span></div><p>{inventory?.log || (loading ? 'Connecting to the inventory service…' : 'Waiting for an operation.')}</p></div>
          <span className="log-chip">LATEST OPERATION</span>
        </section>

        <section className="kpi-grid" aria-label="Sales leaders">
          <article className="kpi-card best-card">
            <div className="kpi-top"><span className="kpi-icon best-icon"><Icon name="trend" /></span><span className="heap-pill">MAX-HEAP ROOT</span></div>
            <div className="kpi-caption">Best-selling product</div>
            <div className="kpi-product"><ProductLabel product={inventory?.bestSelling} /></div>
            <div className="kpi-footer"><span>{inventory?.bestSelling?.unitsSold ?? '—'}</span> units sold <span className="footer-note"><Icon name="arrow" size={15} /> Highest volume</span></div>
          </article>
          <article className="kpi-card worst-card">
            <div className="kpi-top"><span className="kpi-icon worst-icon"><Icon name="layers" /></span><span className="heap-pill">MIN-HEAP ROOT</span></div>
            <div className="kpi-caption">Lowest-selling product</div>
            <div className="kpi-product"><ProductLabel product={inventory?.worstSelling} /></div>
            <div className="kpi-footer"><span>{inventory?.worstSelling?.unitsSold ?? '—'}</span> units sold <span className="footer-note"><Icon name="layers" size={15} /> Lowest volume</span></div>
          </article>
          <article className="summary-card">
            <div className="summary-heading">Inventory snapshot</div>
            <div className="summary-line"><span><Icon name="box" size={16} /> Products tracked</span><strong>{products.length}</strong></div>
            <div className="summary-line"><span><Icon name="layers" size={16} /> Units in stock</span><strong>{products.reduce((sum, product) => sum + product.totalQuantity, 0)}</strong></div>
            <div className="summary-line"><span><Icon name="code" size={16} /> Hash table capacity</span><strong>{inventory?.capacity ?? '—'} buckets</strong></div>
          </article>
        </section>

        <section className="forms-grid" aria-label="Inventory actions">
          <form className="action-card" onSubmit={(event) => submitAction(event, 'add', addForm, () => setAddForm({ id: '', name: '', location: '', qty: '' }))}>
            <div className="card-title-row"><span className="form-icon add-icon"><Icon name="plus" /></span><div><h2>Add / restock product</h2><p>Create a product or add stock to a location.</p></div></div>
            <div className="form-fields add-fields">
              <label>Product ID<input required type="number" min="1" value={addForm.id} onChange={(event) => setAddForm({ ...addForm, id: event.target.value })} placeholder="e.g. 101" /></label>
              <label>Product name<input required value={addForm.name} onChange={(event) => setAddForm({ ...addForm, name: event.target.value })} placeholder="e.g. Wireless Mouse" /></label>
              <label>Location<input required value={addForm.location} onChange={(event) => setAddForm({ ...addForm, location: event.target.value })} placeholder="e.g. Warehouse-A" /></label>
              <label>Quantity<input required type="number" min="1" value={addForm.qty} onChange={(event) => setAddForm({ ...addForm, qty: event.target.value })} placeholder="0" /></label>
            </div>
            <button className="submit-button add-button" type="submit"><Icon name="plus" size={17} /> Add to inventory</button>
          </form>

          <form className="action-card" onSubmit={(event) => submitAction(event, 'sell', saleForm, () => setSaleForm({ id: '', location: '', qty: '' }))}>
            <div className="card-title-row"><span className="form-icon sale-icon"><Icon name="cart" /></span><div><h2>Record a sale</h2><p>Deduct stock and update both sales heaps.</p></div></div>
            <div className="form-fields sale-fields">
              <label>Product ID<input required type="number" min="1" value={saleForm.id} onChange={(event) => setSaleForm({ ...saleForm, id: event.target.value })} placeholder="e.g. 101" /></label>
              <label>Location<input required value={saleForm.location} onChange={(event) => setSaleForm({ ...saleForm, location: event.target.value })} placeholder="e.g. Warehouse-A" /></label>
              <label>Quantity sold<input required type="number" min="1" value={saleForm.qty} onChange={(event) => setSaleForm({ ...saleForm, qty: event.target.value })} placeholder="0" /></label>
            </div>
            <button className="submit-button sale-button" type="submit"><Icon name="cart" size={17} /> Record sale</button>
          </form>
        </section>

        <section className="panel inventory-panel" id="inventory">
          <div className="panel-heading"><div><div className="eyebrow">LINKED LIST VIEW</div><h2>Product availability by location</h2><p>Each product's singly linked list, in insertion order.</p></div><span className="count-pill">{products.length} PRODUCTS</span></div>
          <div className="table-scroll">
            <table>
              <thead><tr><th>PRODUCT</th><th>PRODUCT ID</th><th>LOCATIONS · SINGLY LINKED LIST</th><th>UNITS SOLD</th><th>TOTAL STOCK</th></tr></thead>
              <tbody>
                {products.map((product) => (
                  <tr key={product.productId}>
                    <td><ProductLabel product={product} /></td>
                    <td><span className="id-value">#{product.productId}</span></td>
                    <td><div className="location-chain">{product.locations.map((location, index) => <span className="location-node" key={location.locationName}><span className="location-name"><Icon name="pin" size={13} />{location.locationName}: <b>{location.quantity}</b></span><span className="chain-arrow">{index < product.locations.length - 1 ? '→' : '→ null'}</span></span>)}</div></td>
                    <td><span className="sold-value">{product.unitsSold}</span></td>
                    <td><span className={`stock-pill ${product.totalQuantity === 0 ? 'out-of-stock' : ''}`}>{product.totalQuantity} units</span></td>
                  </tr>
                ))}
                {!loading && products.length === 0 && <tr><td className="empty-row" colSpan="5">No products in inventory yet. Add one above to get started.</td></tr>}
              </tbody>
            </table>
          </div>
        </section>

        <section className="panel hash-panel" id="hash-table">
          <div className="panel-heading hash-heading"><div><div className="eyebrow">CUSTOM HASH TABLE · LINEAR PROBING</div><h2>Memory bucket grid</h2><p>Modulo division: <code>H(key) = key % {inventory?.capacity ?? 11}</code> · Initial capacity 11</p></div><span className="capacity-pill">{bucketEntries.length || 11} BUCKETS</span></div>
          <div className="bucket-grid">
            {bucketEntries.map((bucket) => (
              <div className={`bucket-card ${bucket.product ? 'occupied' : ''} ${bucket.collision ? 'collided' : ''}`} key={bucket.bucketIndex}>
                <div className="bucket-title">Bucket [{bucket.bucketIndex}]</div>
                {bucket.product ? (
                  <><div className="bucket-product"><span className="bucket-product-name">{bucket.product.name}</span><span className="bucket-id">ID {bucket.product.productId}</span></div><div className="bucket-hash">H({bucket.product.productId}) = {bucket.homeIndex}</div>{bucket.collision && <span className="collision-tag">↳ LINEAR PROBE</span>}</>
                ) : <><div className="bucket-empty">∅</div><div className="bucket-hash muted-hash">Empty slot</div></>}
              </div>
            ))}
            {!bucketEntries.length && Array.from({ length: 11 }, (_, index) => <div className="bucket-card" key={index}><div className="bucket-title">Bucket [{index}]</div><div className="bucket-empty">∅</div><div className="bucket-hash muted-hash">Empty slot</div></div>)}
          </div>
          <div className="bucket-legend"><span><i className="legend-dot filled" /> Occupied bucket</span><span><i className="legend-dot collision" /> Collision / linearly probed</span><span>Open addressing · Linear probing · Load factor threshold 0.75</span></div>
        </section>

        <footer className="page-footer"><span>STOCKROOM <b>·</b> MCAL11 ADVANCED DATA STRUCTURES</span><span>Built with custom hash table, singly linked list &amp; binary heaps</span></footer>
      </main>
    </div>
  )
}

export default App
