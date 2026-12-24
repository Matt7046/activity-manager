"use client";
import { extendObservable } from "mobx";

class BaseStore {
    private static _lang: string | null = null;
    constructor() {
        extendObservable(this, {
            // Proprietà e metodi comuni
        });
    }

    getLang(): string | null {
        return localStorage.getItem('lang'); // Salva la lingua nel localStorage
    }
    
    setLang(lang: string) {
        BaseStore._lang = lang;
        localStorage.setItem("lang", lang); // Salva la lingua nel localStorage
    }


}

export const baseStore = new BaseStore();
export default BaseStore;

