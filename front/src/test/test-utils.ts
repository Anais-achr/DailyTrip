import { mount, VueWrapper } from '@vue/test-utils'
import { Component } from 'vue'

export class TestUtils {
  static mountComponent(component: Component, options: any = {}): VueWrapper<any> {
    return mount(component, {
      global: {
        stubs: {
        },
        mocks: {
        }
      },
      ...options
    })
  }

  static createMockActivity(overrides: any = {}) {
    return {
      id: 1,
      name: 'Test Activity',
      latitude: 48.8566,
      longitude: 2.3522,
      address: 'Test Address',
      openHours: '9h-18h',
      awards: 'Test Award',
      vegan: false,
      gluten: false,
      vegetarian: false,
      avgRating: 4.5,
      priceLevel: 2,
      cuisines: ['french'],
      phone: '0123456789',
      description: 'Test description',
      website: 'https://test.com',
      types: ['restaurant'],
      resultType: 'restaurant',
      travelTime: '15min',
      ...overrides
    }
  }

  static createMockSuggestion(overrides: any = {}) {
    return {
      id: 1,
      name: 'Test Suggestion',
      latitude: 48.8566,
      longitude: 2.3522,
      address: 'Test Address',
      openHours: '9h-18h',
      awards: 'Test Award',
      vegan: false,
      gluten: false,
      vegetarian: false,
      avgRating: 4.5,
      priceLevel: 2,
      cuisines: ['french'],
      phone: '0123456789',
      description: 'Test description',
      website: 'https://test.com',
      types: ['restaurant'],
      resultType: 'restaurant',
      ...overrides
    }
  }

  static async waitForElement(wrapper: VueWrapper<any>, selector: string, timeout = 1000) {
    return new Promise((resolve, reject) => {
      const startTime = Date.now()
      
      const checkElement = () => {
        const element = wrapper.find(selector)
        if (element.exists()) {
          resolve(element)
        } else if (Date.now() - startTime > timeout) {
          reject(new Error(`Element ${selector} not found within ${timeout}ms`))
        } else {
          setTimeout(checkElement, 10)
        }
      }
      
      checkElement()
    })
  }

  static async clickButton(wrapper: VueWrapper<any>, selector: string) {
    const button = wrapper.find(selector)
    if (!button.exists()) {
      throw new Error(`Button ${selector} not found`)
    }
    await button.trigger('click')
    await wrapper.vm.$nextTick()
  }
  
  static async typeInInput(wrapper: VueWrapper<any>, selector: string, value: string) {
    const input = wrapper.find(selector)
    if (!input.exists()) {
      throw new Error(`Input ${selector} not found`)
    }
    await input.setValue(value)
    await wrapper.vm.$nextTick()
  }
}
