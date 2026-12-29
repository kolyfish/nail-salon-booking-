const FAILURE = '連線失敗，請稍後再試。'
const BUSY = '現在預約的人比較多，請稍後再試。'

const callApi = (url, root, options = {}) =>
  fetch(url, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      // 少了這個 header，登入逾時後 Spring 會記住 API 網址，重新登入就被導到 JSON 頁面
      'X-Requested-With': 'XMLHttpRequest',
      [root.dataset.csrfHeader]: root.dataset.csrf
    }
  })

// 403 是 CSRF token 過期，例如在另一個分頁重新登入過；和 401 一樣重新載入就能恢復
const isLoggedOut = status => status === 401 || status === 403

const NOTICE = 'notice'
const reloadWithNotice = () => {
  sessionStorage.setItem(NOTICE, '登入狀態已更新，剛才的操作沒有完成，請重新操作。')
  location.reload()
}
const notice = sessionStorage.getItem(NOTICE)
const noticeBox = document.getElementById('error')
if (notice && noticeBox) {
  noticeBox.textContent = notice
  sessionStorage.removeItem(NOTICE)
}

// 按上一頁時瀏覽器可能還原舊畫面，時段已過期且按鈕仍是停用狀態
window.addEventListener('pageshow', event => {
  if (event.persisted) location.reload()
})

const bookRoot = document.getElementById('book')
if (bookRoot) {
  const date = document.getElementById('date')
  const slots = document.getElementById('slots')
  const message = document.getElementById('slot-message')
  const confirmBox = document.getElementById('confirm')
  const submit = document.getElementById('submit')
  const error = document.getElementById('error')
  const { serviceId } = bookRoot.dataset
  let startAt = null
  let latest = 0
  // 送出後斷線時，預約可能其實已經成立
  let unsure = false

  const choose = (button, time) => {
    slots.querySelectorAll('button').forEach(b => b.setAttribute('aria-pressed', b === button))
    startAt = `${date.value}T${time}`
    const day = new Date(`${date.value}T00:00`).toLocaleDateString('zh-TW', { month: 'long', day: 'numeric', weekday: 'long' })
    document.getElementById('summary').textContent = `${document.querySelector('h1').textContent}，${day} ${time}`
    error.textContent = ''
    confirmBox.hidden = false
  }

  const loadSlots = async () => {
    // 快速切換日期時，較慢的舊回應不能蓋掉新的
    const request = ++latest
    startAt = null
    confirmBox.hidden = true
    slots.replaceChildren()
    if (!date.value) {
      message.textContent = '請選擇日期。'
      return
    }
    message.textContent = '查詢中…'
    try {
      const res = await callApi(`/api/availability?serviceId=${serviceId}&date=${date.value}`, bookRoot)
      if (request !== latest) return
      if (isLoggedOut(res.status)) return reloadWithNotice()
      if (!res.ok) throw new Error(`HTTP ${res.status}`)
      const data = await res.json()
      if (request !== latest) return
      message.textContent = data.slots.length ? '' : '這天沒有可預約的時段，請換一天。'
      data.slots.forEach(time => {
        const button = document.createElement('button')
        button.type = 'button'
        button.textContent = time
        button.setAttribute('aria-pressed', false)
        button.addEventListener('click', () => choose(button, time))
        slots.append(button)
      })
    } catch (e) {
      console.error('查詢時段失敗', e)
      if (request === latest) message.textContent = FAILURE
    }
  }

  submit.addEventListener('click', async () => {
    submit.disabled = true
    error.textContent = ''
    try {
      const res = await callApi('/api/appointments', bookRoot, {
        method: 'POST',
        body: JSON.stringify({ serviceId, startAt })
      })
      if (res.ok) return location.assign('/my-bookings?booked')
      if (isLoggedOut(res.status)) return reloadWithNotice()
      if (res.status === 409) {
        await loadSlots()
        error.textContent = unsure
          ? '這個時段已被預約，可能就是你剛才送出的那筆，請先到「我的預約」確認。'
          : '這個時段剛被預約走了，請選其他時段。'
      } else if (res.status === 422) {
        error.textContent = '每人最多保留 3 筆未來的預約，請先取消一筆再預約。'
      } else if (res.status === 503) {
        error.textContent = BUSY
      } else {
        throw new Error(`HTTP ${res.status}`)
      }
      // 503 還不知道上一次有沒有成立，要保留提醒
      if (res.status !== 503) unsure = false
    } catch (e) {
      console.error('建立預約失敗', e)
      unsure = true
      error.textContent = '連線失敗，請先到「我的預約」確認有沒有成立，再重試。'
    }
    // 不能用 finally：成功後換頁前按鈕會恢復，再按一次就會和自己的預約衝突
    submit.disabled = false
  })

  date.addEventListener('change', () => {
    error.textContent = ''
    loadSlots()
  })
  // 按上一頁時，瀏覽器會在程式執行後才還原日期欄位；太早查詢會顯示成別天的時段
  window.addEventListener('pageshow', loadSlots)
}

const bookingsRoot = document.getElementById('bookings')
if (bookingsRoot) {
  bookingsRoot.addEventListener('click', async event => {
    const button = event.target.closest('[data-cancel]')
    if (!button) return
    // 取消後時段會立刻釋出，所以要按第二次才真的送出
    if (!button.dataset.armed) {
      button.dataset.armed = 'true'
      button.textContent = '確定取消？'
      return
    }
    button.disabled = true
    try {
      const res = await callApi(`/api/appointments/${button.dataset.cancel}/cancel`, bookingsRoot, { method: 'POST' })
      if (res.ok) return location.assign('/my-bookings?cancelled')
      if (isLoggedOut(res.status)) return reloadWithNotice()
      if (res.status !== 409 && res.status !== 503) throw new Error(`HTTP ${res.status}`)
      document.getElementById('error').textContent = res.status === 503 ? BUSY : '預約時間已過，無法取消。'
    } catch (e) {
      console.error('取消預約失敗', e)
      document.getElementById('error').textContent = FAILURE
    }
    button.disabled = false
  })
}
