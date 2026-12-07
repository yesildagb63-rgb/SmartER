import { NextRequest, NextResponse } from 'next/server';

const base = () => (process.env.SMARTER_API_URL || 'https://smarter-production-efe8fd1e.up.railway.app/api').replace(/\/$/, '');
async function handle(req: NextRequest, ctx: {params: Promise<{path:string[]}>}) {
 const path = (await ctx.params).path.join('/');
 const login = path === 'auth/login' && req.method === 'POST';
 const logout = path === 'auth/logout' && req.method === 'POST';
 const allowed = req.method === 'GET' ? /^(health|auth\/me|snapshot\/paged|patients\/\d+|admin\/(staff|audit|enrollment|catalog|transfer\/(capacity|history))|hash\/statistics|websocket\/statistics)$/.test(path) : /^(auth\/(login|logout|enroll)|patients|patients\/treat\/\d+|admin\/(staff|staff\/\d+\/(status|role|password)|enrollment\/invite|enrollment\/\d+\/(approve|reject)|transfer\/(capacity|move)))$/.test(path);
 if (!allowed) return NextResponse.json({error:'Not allowed'}, {status:404});
 if (req.method === 'POST' && req.headers.get('origin') !== req.nextUrl.origin && req.headers.get('origin') !== `https://${req.headers.get('host')}`) return NextResponse.json({error:'Invalid origin'}, {status:403});
 const cookie = {httpOnly:true,secure:process.env.NODE_ENV==='production',sameSite:'strict' as const,path:'/'};
 if(logout){const r=NextResponse.json({ok:true});r.cookies.set('smarter_session','',{...cookie,maxAge:0});return r;}
 const token=req.cookies.get('smarter_session')?.value;
 if(!token && !login && path!=='health' && path!=='auth/enroll') return NextResponse.json({error:'Login required'},{status:401});
 try {
 const headers:Record<string,string>={'Accept':'application/json'};
 if(token && !login) headers.Authorization=`Bearer ${token}`;
 if(req.method==='POST') headers['Content-Type']='application/json';
 const response=await fetch(`${base()}/${path}${req.nextUrl.search}`,{method:req.method,headers,body:req.method==='POST'?await req.text():undefined,cache:'no-store',redirect:'error',signal:AbortSignal.timeout(15000)});
 const data=await response.json().catch(()=>null);
 if(!response.ok) return NextResponse.json({error:`API ${response.status}`},{status:response.status});
 if(login){if(!data?.token || !data?.user) return NextResponse.json({error:'Invalid login response'},{status:502});const r=NextResponse.json(data.user,{headers:{'Cache-Control':'no-store'}});r.cookies.set('smarter_session',data.token,{...cookie,maxAge:Math.min(Number(data.expiresIn)||1800,1800)});return r;}
 return NextResponse.json(data,{headers:{'Cache-Control':'no-store'}});
 } catch {return NextResponse.json({error:'Backend unavailable'},{status:502});}
}
export const GET=handle;
export const POST=handle;
