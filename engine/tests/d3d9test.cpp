#include <windows.h>
#include <d3d9.h>
#include <stdio.h>

int main() {
    setvbuf(stdout, NULL, _IONBF, 0);
    HINSTANCE inst = GetModuleHandleA(NULL);
    WNDCLASSA wc = {};
    wc.lpfnWndProc = DefWindowProcA;
    wc.hInstance = inst;
    wc.lpszClassName = "d3d9test";
    RegisterClassA(&wc);
    HWND hwnd = CreateWindowA("d3d9test", "d3d9test", WS_OVERLAPPEDWINDOW | WS_VISIBLE,
                              0, 0, 640, 480, NULL, NULL, inst, NULL);
    IDirect3D9 *d3d = Direct3DCreate9(D3D_SDK_VERSION);
    if (!d3d) { printf("Direct3DCreate9 failed\n"); return 1; }
    D3DADAPTER_IDENTIFIER9 id = {};
    if (SUCCEEDED(d3d->GetAdapterIdentifier(0, 0, &id))) printf("adapter: %s\n", id.Description);
    D3DPRESENT_PARAMETERS pp = {};
    pp.Windowed = TRUE;
    pp.SwapEffect = D3DSWAPEFFECT_DISCARD;
    pp.BackBufferFormat = D3DFMT_UNKNOWN;
    IDirect3DDevice9 *dev = NULL;
    HRESULT hr = d3d->CreateDevice(D3DADAPTER_DEFAULT, D3DDEVTYPE_HAL, hwnd,
                                   D3DCREATE_SOFTWARE_VERTEXPROCESSING, &pp, &dev);
    printf("CreateDevice hr=0x%08x\n", (unsigned)hr);
    if (FAILED(hr)) return 2;
    DWORD start = GetTickCount();
    int frames = 0;
    while (GetTickCount() - start < 3000) {
        MSG msg;
        while (PeekMessageA(&msg, NULL, 0, 0, PM_REMOVE)) { TranslateMessage(&msg); DispatchMessageA(&msg); }
        dev->Clear(0, NULL, D3DCLEAR_TARGET, D3DCOLOR_XRGB(200, 30, 30), 1.0f, 0);
        dev->Present(NULL, NULL, NULL, NULL);
        frames++;
    }
    printf("frames in 3s: %d\n", frames);
    return 0;
}
