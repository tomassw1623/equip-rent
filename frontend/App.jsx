// https://andongmin.com/dev-note/docs/react/ch2/ch2-5/ · https://daleseo.com/js-window-fetch/

import { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';

async function api(path, method = 'GET', data) {
    const response = await fetch('/api' + path, {
        method,
        headers: method === 'POST' ? { 'Content-Type': 'application/json', 'X-Equip-Action': '1' } : {},
        body: data === undefined ? undefined : JSON.stringify(data)
    });
    const result = await response.text();
    if (!response.ok) {
        const error = new Error(result ? JSON.parse(result).message : '요청에 실패했어요.');
        error.status = response.status;
        throw error;
    }
    return result ? JSON.parse(result) : null;
}

function App() {
    const [account, setAccount] = useState(null);
    const [loading, setLoading] = useState(true);
    const [signup, setSignup] = useState(false);
    const [equipment, setEquipment] = useState([]);
    const [pending, setPending] = useState([]);
    const [message, setMessage] = useState('');
    const [busy, setBusy] = useState(false);

    async function refresh(user) {
        setEquipment(await api('/equipment'));
        setPending(user.admin ? await api('/users/pending') : []);
    }

    useEffect(() => {
        (async () => {
            try {
                const user = await api('/session');
                setAccount(user);
                await refresh(user);
            } catch (error) {
                if (error.status !== 401) setMessage(error.message);
            } finally {
                setLoading(false);
            }
        })();
    }, []);

    async function run(action) {
        setBusy(true);
        setMessage('');
        try {
            await action();
        } catch (error) {
            if (account && error.status === 401) setAccount(null);
            setMessage(error.message);
        } finally {
            setBusy(false);
        }
    }

    function submitAccountForm(event) {
        event.preventDefault();
        const values = Object.fromEntries(new FormData(event.currentTarget));
        run(async () => {
            if (signup) {
                await api('/signup', 'POST', values);
                setSignup(false);
                setMessage('가입했어요. 관리자 승인 후 로그인해주세요.');
                return;
            }
            const user = await api('/login', 'POST', values);
            setAccount(user);
            await refresh(user);
        });
    }

    function change(path, success, data) {
        return run(async () => {
            await api(path, 'POST', data);
            await refresh(account);
            setMessage(success);
        });
    }

    function switchAccountForm() {
        setSignup(!signup);
        setMessage('');
    }

    function logout() {
        run(async () => {
            await api('/logout', 'POST');
            setAccount(null);
            setEquipment([]);
            setPending([]);
        });
    }

    function registerEquipment(event) {
        event.preventDefault();
        const form = event.currentTarget;
        const values = Object.fromEntries(new FormData(form));

        run(async () => {
            await api('/equipment', 'POST', values);
            form.reset();
            await refresh(account);
            setMessage('장비를 등록했어요.');
        });
    }

    function startRepair(event, path) {
        event.preventDefault();
        const values = Object.fromEntries(new FormData(event.currentTarget));
        change(path + '/repair', '수리를 시작했어요.', values);
    }

    return <main>
        <h1>장비 대여</h1>
        <p role="status">{loading ? '불러오는 중…' : message}</p>
        {!loading && !account && <section>
            <h2>{signup ? '회원가입' : '로그인'}</h2>
            <form key={String(signup)} onSubmit={submitAccountForm}>
                <p><label>아이디<input name="loginId" autoComplete="username" required maxLength={20} /></label></p>
                <p><label>비밀번호<input name="password" type="password" required
                    autoComplete={signup ? 'new-password' : 'current-password'} /></label></p>
                <button disabled={busy}>{signup ? '가입 신청' : '로그인'}</button>
                <button type="button" disabled={busy} onClick={switchAccountForm}>
                    {signup ? '로그인으로' : '회원가입'}
                </button>
            </form>
        </section>}
        {account && <>
            <div>
                <span>{account.loginId}{account.admin && ' (관리자)'}</span>
                <button disabled={busy} onClick={logout}>로그아웃</button>
            </div>
            {account.admin && <section>
                <h2>가입 승인</h2>
                {pending.length === 0 && <p>승인 대기 중인 계정이 없어요.</p>}
                {pending.map(user => <article key={user.id}>
                    <span>{user.loginId} </span>
                    <button disabled={busy} onClick={() => change('/users/' + user.id + '/approve', '가입을 승인했어요.')}>승인</button>
                </article>)}
                <h2>장비 등록</h2>
                <form onSubmit={registerEquipment}>
                    <p><label>자산번호<input name="assetNo" required maxLength={20} /></label></p>
                    <p><label>장비명<input name="name" required maxLength={40} /></label></p>
                    <button disabled={busy}>등록</button>
                </form>
            </section>}
            <section>
                <h2>장비 목록</h2>
                {equipment.length === 0 && <p>등록된 장비가 없어요.</p>}
                {equipment.map(item => {
                    const path = '/equipment/' + item.id;
                    return <article key={item.id}>
                        <h3>{item.name}</h3>
                        <p>{item.assetNo} · {item.status}</p>
                        <div>
                            {item.status === '대여 가능' && <button disabled={busy}
                                onClick={() => change(path + '/rent', '대여했어요.')}>대여</button>}
                            {item.canReturn && <button disabled={busy}
                                onClick={() => change(path + '/return', '반납했어요.')}>반납</button>}
                            {account.admin && item.status === '수리 중' && <button disabled={busy}
                                onClick={() => change(path + '/finish-repair', '수리를 마쳤어요.')}>수리 완료</button>}
                            {account.admin && item.status === '대여 가능' && <form onSubmit={event => startRepair(event, path)}>
                                <p><label>수리 내용<input name="note" required maxLength={200} /></label></p>
                                <button disabled={busy}>수리 시작</button>
                            </form>}
                        </div>
                    </article>;
                })}
            </section>
        </>}
    </main>;
}

createRoot(document.getElementById('root')).render(<App />);
